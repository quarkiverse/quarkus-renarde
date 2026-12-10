package io.quarkiverse.renarde.deployment;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriBuilder;

import org.jboss.jandex.DotName;
import org.jboss.jandex.Type;
import org.jboss.jandex.Type.Kind;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import io.quarkiverse.renarde.Controller;
import io.quarkiverse.renarde.router.Router;
import io.quarkus.gizmo.AssignableResultHandle;
import io.quarkus.gizmo.BranchResult;
import io.quarkus.gizmo.BytecodeCreator;
import io.quarkus.gizmo.ClassTransformer;
import io.quarkus.gizmo.MethodCreator;
import io.quarkus.gizmo.MethodDescriptor;
import io.quarkus.gizmo.ResultHandle;
import io.quarkus.runtime.LaunchMode;
import io.quarkus.runtime.util.HashUtil;

/**
 * This visitor augments controllers, to generate methods for building URIs and replacing calls
 * to controller public methods to replace them with redirects. See AugmentedController in the tests
 * for a manually augmented version to explain what we do here.
 */
public class ControllerVisitor implements BiFunction<String, ClassVisitor, ClassVisitor> {

    public static final DotName DOTNAME_LONG = DotName.createSimple(Long.class.getName());
    public static final DotName DOTNAME_OPTIONAL = DotName.createSimple(Optional.class.getName());

    public static final String ROUTER_BINARY_NAME = Router.class.getName().replace('.', '/');
    public static final String CONTROLLER_BINARY_NAME = Controller.class.getName().replace('.', '/');
    public static final String CONTROLLER_DESCRIPTOR = "L" + CONTROLLER_BINARY_NAME + ";";

    static abstract class UriPart {
    }

    static class StaticUriPart extends UriPart {
        public final String part;

        public StaticUriPart(String part) {
            this.part = part;
        }
    }

    static class PathParamUriPart extends UriPart {
        public final String name;
        public final int asmParamIndex;
        public final int paramIndex;
        public final boolean declared;

        public PathParamUriPart(String name, int paramIndex, int asmParamIndex, boolean declared) {
            this.name = name;
            this.asmParamIndex = asmParamIndex;
            this.paramIndex = paramIndex;
            this.declared = declared;
        }
    }

    static class QueryParamUriPart extends UriPart {
        public final String name;
        public final int asmParamIndex;
        public final int paramIndex;

        public QueryParamUriPart(String name, int paramIndex, int asmParamIndex) {
            this.name = name;
            this.paramIndex = paramIndex;
            this.asmParamIndex = asmParamIndex;
        }
    }

    static class ControllerMethod {
        public final String name;
        public final String descriptor;
        public final List<UriPart> parts;
        public final List<Type> parameters;

        public ControllerMethod(String name, String descriptor, List<UriPart> parts, List<Type> parameters) {
            this.name = name;
            this.descriptor = descriptor;
            this.parts = parts;
            this.parameters = parameters;
        }
    }

    static class ControllerClass {
        public final String className;
        public final String superClass;
        public final boolean isAbstract;
        public final Map<String, ControllerMethod> methods;

        public ControllerClass(String className, String superClass, boolean isAbstract, Map<String, ControllerMethod> methods) {
            this.className = className;
            this.superClass = superClass;
            this.isAbstract = isAbstract;
            this.methods = methods;
        }

        public Map<String, ControllerMethod> getMethods(Map<String, ControllerClass> methodsByClass) {
            ControllerClass superController = methodsByClass.get(superClass);
            if (superController == null) {
                return methods;
            }
            Map<String, ControllerMethod> superMethods = superController.getMethods(methodsByClass);
            Map<String, ControllerMethod> allMethods = new HashMap<>(superMethods);
            allMethods.putAll(methods);
            return allMethods;
        }
    }

    Map<String, ControllerClass> controllers;

    public ControllerVisitor(Map<String, ControllerClass> controllers) {
        this.controllers = controllers;
    }

    @Override
    public ClassVisitor apply(String className, ClassVisitor visitor) {
        ControllerClass controller = controllers.get(className);
        // the methods are added by Gizmo at the end of the class, past the rewriting of the existing methods
        ClassTransformer transformer = new ClassTransformer(className);
        for (ControllerMethod method : controller.methods.values()) {
            makeUriMethod(transformer, className, method);
            makeUriVarargsMethod(transformer, className, method);
            makeRedirectMethod(transformer, className, method);
        }
        return new ControllerClassVisitor(controller, controllers, transformer.applyTo(visitor));
    }

    public static class ControllerClassVisitor extends ClassVisitor {

        private String className;
        private ControllerClass controller;
        private Map<String, ControllerClass> controllers;

        public ControllerClassVisitor(ControllerClass controller, Map<String, ControllerClass> controllers,
                ClassVisitor classVisitor) {
            super(Opcodes.ASM9, classVisitor);
            this.controller = controller;
            this.controllers = controllers;
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
            super.visit(version, access, name, signature, superName, interfaces);
            this.className = name;
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
            MethodVisitor visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
            return new RouterMethodVisitor(Opcodes.ASM9, visitor) {

                @Override
                public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                    boolean cleanupTarget = false;
                    if (opcode == Opcodes.INVOKEVIRTUAL) {
                        String ownerClass = owner.replace('/', '.');
                        ControllerClass ownerController = controllers.get(ownerClass);
                        String key = name + "/" + descriptor;
                        if (ownerController != null && ownerController.methods.get(key) != null) {
                            // first invoke the redirect hook this.beforeRedirect()
                            super.visitIntInsn(Opcodes.ALOAD, 0);
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, CONTROLLER_BINARY_NAME, "beforeRedirect", "()V",
                                    false);
                            /*
                             * We turn this.method(…) calls into (static) __redirect$method(…) calls
                             */
                            name = "__redirect$" + name;
                            // turn it into a static call and ignore the target until after the call
                            opcode = Opcodes.INVOKESTATIC;
                            cleanupTarget = true;
                        } else if (owner.equals(className)
                                && name.equals("redirect")
                                && descriptor.equals("(Ljava/lang/Class;)" + CONTROLLER_DESCRIPTOR)) {
                            /*
                             * We replace this.redirect(Class) calls with null on the stack
                             */
                            super.visitInsn(Opcodes.POP); // get rid of Class param
                            super.visitInsn(Opcodes.POP); // get rid of this target
                            super.visitInsn(Opcodes.ACONST_NULL); // insert null target for next static call
                            // do not call the method
                            return;
                        }
                    }
                    super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                    if (cleanupTarget) {
                        /*
                         * If we've replaced a virtual call with a static call, we need to remove the extraneous target
                         * instance from the stack, which is sitting behind the call's return value (if any)
                         */
                        if (descriptor.endsWith(")J") || descriptor.endsWith(")D")) {
                            // we have a return value to get around, which takes two slots
                            super.visitInsn(Opcodes.DUP2_X1); // [null, ret, ret] -> [ret, null, ret]
                            super.visitInsn(Opcodes.POP2); // [ret, null]
                        } else if (!descriptor.endsWith(")V")) {
                            // we have a return value to get around
                            super.visitInsn(Opcodes.SWAP); // [null, ret] -> [ret, null]
                        }
                        super.visitInsn(Opcodes.POP); // get rid of null target
                    }
                }
            };
        }

        static String uriVarargsName(String name, String descriptor) {
            return "__urivarargs$" + name + "$" + HashUtil.sha1(descriptor);
        }
    }

    private static final int SYNTHETIC_STATIC = Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC;

    private static final MethodDescriptor PATH = MethodDescriptor.ofMethod(UriBuilder.class, "path", UriBuilder.class,
            String.class);
    private static final MethodDescriptor RESOLVE_TEMPLATE = MethodDescriptor.ofMethod(UriBuilder.class,
            "resolveTemplate", UriBuilder.class, String.class, Object.class);
    private static final MethodDescriptor QUERY_PARAM = MethodDescriptor.ofMethod(UriBuilder.class, "queryParam",
            UriBuilder.class, String.class, Object[].class);
    private static final MethodDescriptor BUILD = MethodDescriptor.ofMethod(UriBuilder.class, "build", URI.class,
            Object[].class);
    private static final MethodDescriptor OPTIONAL_IS_PRESENT = MethodDescriptor.ofMethod(Optional.class, "isPresent",
            boolean.class);
    private static final MethodDescriptor OPTIONAL_GET = MethodDescriptor.ofMethod(Optional.class, "get", Object.class);
    private static final MethodDescriptor OPTIONAL_EMPTY = MethodDescriptor.ofMethod(Optional.class, "empty",
            Optional.class);
    private static final MethodDescriptor ROUTER_OF_NULLABLE = MethodDescriptor.ofMethod(Router.class, "ofNullable",
            Optional.class, Object.class);
    private static final MethodDescriptor ROUTER_CONVERT_PARAM = MethodDescriptor.ofMethod(Router.class,
            "convertParam", Object.class, Object.class, Class.class);
    private static final MethodDescriptor SEE_OTHER = MethodDescriptor.ofMethod(Controller.class, "seeOther",
            Response.class, URI.class);

    /**
     * The signature of the __uri$ method: same parameters as the controller method but takes an extra boolean to
     * say if it is absolute, and returns a URI.
     */
    private static MethodDescriptor uriMethod(String className, ControllerMethod method) {
        String[] parameters = new String[method.parameters.size() + 1];
        parameters[0] = "Z";
        for (int i = 0; i < method.parameters.size(); i++) {
            parameters[i + 1] = method.parameters.get(i).descriptor();
        }
        return MethodDescriptor.ofMethod(className, "__uri$" + method.name, "Ljava/net/URI;", parameters);
    }

    private static String[] parameterDescriptors(ControllerMethod method) {
        return method.parameters.stream().map(Type::descriptor).toArray(String[]::new);
    }

    /**
     * Generates a URI to the action. This has the same parameters as the action, plus a first boolean parameter which
     * says if the URI is absolute. See AugmentedController in the tests for a manually written version.
     */
    private static void makeUriMethod(ClassTransformer transformer, String className, ControllerMethod method) {
        MethodCreator mc = transformer.addMethod(uriMethod(className, method));
        mc.setModifiers(SYNTHETIC_STATIC);
        // UriBuilder uri = Router.getUriBuilder(absolute)
        // check if we are in test
        String factory = LaunchMode.current() == LaunchMode.TEST ? "getTestUriBuilder" : "getUriBuilder";
        ResultHandle uri = mc.invokeStaticMethod(
                MethodDescriptor.ofMethod(Router.class, factory, UriBuilder.class, boolean.class), mc.getMethodParam(0));
        for (UriPart part : method.parts) {
            if (part instanceof StaticUriPart staticPart) {
                // uri.path("Users");
                mc.invokeVirtualMethod(PATH, uri, mc.load(staticPart.part));
            } else if (part instanceof PathParamUriPart pathPart) {
                if (!pathPart.declared) {
                    // uri.path("{param}");
                    mc.invokeVirtualMethod(PATH, uri, mc.load("{" + pathPart.name + "}"));
                }
                // uri.resolveTemplate("userName", userName);
                // the first parameter is the absolute boolean
                ResultHandle value = mc.getMethodParam(pathPart.paramIndex + 1);
                mc.invokeVirtualMethod(RESOLVE_TEMPLATE, uri, mc.load(pathPart.name),
                        box(mc, value, method.parameters.get(pathPart.paramIndex)));
            } else if (part instanceof QueryParamUriPart queryPart) {
                /*
                 * if(queryParam != null){ // or queryParam.isPresent() for Optional
                 * Object[] params = new Object[1];
                 * params[0] = queryParam; // or queryParam.get() for Optional
                 * uri.queryParam("queryParam", params);
                 * }
                 */
                Type paramType = method.parameters.get(queryPart.paramIndex);
                ResultHandle value = mc.getMethodParam(queryPart.paramIndex + 1);
                BytecodeCreator block = mc;
                if (paramType.name().equals(DOTNAME_OPTIONAL)) {
                    block = mc.ifTrue(mc.invokeVirtualMethod(OPTIONAL_IS_PRESENT, value)).trueBranch();
                } else if (paramType.kind() != Kind.PRIMITIVE) {
                    block = mc.ifNull(value).falseBranch();
                }
                ResultHandle params = block.newArray(Object.class, 1);
                ResultHandle element = paramType.name().equals(DOTNAME_OPTIONAL)
                        // un-box from optional
                        ? block.invokeVirtualMethod(OPTIONAL_GET, value)
                        : box(block, value, paramType);
                block.writeArrayValue(params, 0, element);
                block.invokeVirtualMethod(QUERY_PARAM, uri, block.load(queryPart.name), params);
            }
        }
        // return uri.build();
        mc.returnValue(mc.invokeVirtualMethod(BUILD, uri, mc.newArray(Object.class, 0)));
    }

    private static ResultHandle box(BytecodeCreator creator, ResultHandle value, Type type) {
        // Gizmo boxes primitives passed where an Object is expected, but be explicit
        return type.kind() == Kind.PRIMITIVE ? creator.smartCast(value, boxedClass(type)) : value;
    }

    private static Class<?> boxedClass(Type primitive) {
        return switch (primitive.asPrimitiveType().primitive()) {
            case BOOLEAN -> Boolean.class;
            case BYTE -> Byte.class;
            case SHORT -> Short.class;
            case CHAR -> Character.class;
            case INT -> Integer.class;
            case LONG -> Long.class;
            case FLOAT -> Float.class;
            case DOUBLE -> Double.class;
        };
    }

    /**
     * Generates a URI to the action, varargs variant, called from the views and the Router.getURI substitution.
     * This supports calling with less parameters, and relies on default values.
     */
    private static void makeUriVarargsMethod(ClassTransformer transformer, String className, ControllerMethod method) {
        // add descriptor hash to method name since signature doesn't include parameters
        MethodCreator mc = transformer.addMethod(MethodDescriptor.ofMethod(className,
                ControllerClassVisitor.uriVarargsName(method.name, method.descriptor), URI.class, boolean.class,
                Object[].class));
        mc.setModifiers(SYNTHETIC_STATIC | Opcodes.ACC_VARARGS);
        ResultHandle absolute = mc.getMethodParam(0);
        ResultHandle varargs = mc.getMethodParam(1);
        ResultHandle length = mc.arrayLength(varargs);
        // FIXME: ignore non-path/query params
        ResultHandle[] arguments = new ResultHandle[method.parameters.size() + 1];
        arguments[0] = absolute;
        int index = 0;
        for (Type parameterType : method.parameters) {
            // varargs.length > index ? (cast)varargs[index] : default-value
            AssignableResultHandle argument = mc.createVariable(parameterType.descriptor());
            BranchResult hasValue = mc.ifIntegerGreaterThan(length, mc.load(index));
            BytecodeCreator present = hasValue.trueBranch();
            present.assign(argument, convertVarargs(present, present.readArrayValue(varargs, index), parameterType));
            BytecodeCreator absent = hasValue.falseBranch();
            absent.assign(argument, defaultValue(absent, parameterType));
            // this is a varargs index, not a parameter index
            arguments[index + 1] = argument;
            index++;
        }
        mc.returnValue(mc.invokeStaticMethod(uriMethod(className, method), arguments));
    }

    private static ResultHandle convertVarargs(BytecodeCreator creator, ResultHandle value, Type parameterType) {
        if (parameterType.name().equals(DOTNAME_OPTIONAL)) {
            // wrap into an optional, unless already optional,
            // because this is called from both Router.getURI with optional values, and Qute which does not have optional values
            return creator.invokeStaticMethod(ROUTER_OF_NULLABLE, value);
        }
        // Convert String values (e.g. from Qute templates) to the expected type via Router.convertParam(Object, Class)
        // Boxing is required because we cannot load primitive class constants (e.g. int.class)
        String type = parameterType.kind() == Kind.PRIMITIVE ? boxedClass(parameterType).getName()
                : parameterType.name().toString();
        ResultHandle converted = creator.invokeStaticMethod(ROUTER_CONVERT_PARAM, value, creator.loadClass(type));
        if (parameterType.kind() != Kind.PRIMITIVE) {
            return creator.checkCast(converted, type);
        }
        return switch (parameterType.asPrimitiveType().primitive()) {
            case BOOLEAN -> unbox(creator, converted, Boolean.class, "booleanValue", boolean.class);
            case BYTE -> unbox(creator, converted, Number.class, "byteValue", byte.class);
            case SHORT -> unbox(creator, converted, Number.class, "shortValue", short.class);
            case CHAR -> unbox(creator, converted, Character.class, "charValue", char.class);
            case INT -> unbox(creator, converted, Number.class, "intValue", int.class);
            case LONG -> unbox(creator, converted, Number.class, "longValue", long.class);
            case FLOAT -> unbox(creator, converted, Number.class, "floatValue", float.class);
            case DOUBLE -> unbox(creator, converted, Number.class, "doubleValue", double.class);
        };
    }

    private static ResultHandle unbox(BytecodeCreator creator, ResultHandle value, Class<?> owner, String methodName,
            Class<?> primitive) {
        return creator.invokeVirtualMethod(MethodDescriptor.ofMethod(owner, methodName, primitive),
                creator.checkCast(value, owner));
    }

    private static ResultHandle defaultValue(BytecodeCreator creator, Type parameterType) {
        if (parameterType.kind() == Kind.PRIMITIVE) {
            return switch (parameterType.asPrimitiveType().primitive()) {
                case BOOLEAN -> creator.load(false);
                case BYTE -> creator.load((byte) 0);
                case SHORT -> creator.load((short) 0);
                case CHAR -> creator.load((char) 0);
                case INT -> creator.load(0);
                case LONG -> creator.load(0L);
                case FLOAT -> creator.load(0f);
                case DOUBLE -> creator.load(0d);
            };
        } else if (parameterType.name().equals(DOTNAME_OPTIONAL)) {
            return creator.invokeStaticMethod(OPTIONAL_EMPTY);
        }
        return creator.loadNull();
    }

    /**
     * Generates a method with the same signature as the action (to make it easier for callers), which redirects to
     * the action. This is what calls to the action in other actions are replaced with.
     */
    private static void makeRedirectMethod(ClassTransformer transformer, String className, ControllerMethod method) {
        int lastParen = method.descriptor.lastIndexOf(')');
        String returnDescriptor = method.descriptor.substring(lastParen + 1);
        MethodCreator mc = transformer.addMethod(MethodDescriptor.ofMethod(className, "__redirect$" + method.name,
                returnDescriptor, parameterDescriptors(method)));
        mc.setModifiers(SYNTHETIC_STATIC);
        // redirect(uri(true, param1, param2))
        ResultHandle[] arguments = new ResultHandle[method.parameters.size() + 1];
        arguments[0] = mc.load(true);
        for (int i = 0; i < method.parameters.size(); i++) {
            arguments[i + 1] = mc.getMethodParam(i);
        }
        mc.invokeStaticMethod(SEE_OTHER, mc.invokeStaticMethod(uriMethod(className, method), arguments));
        // seeOther always throws, but we need to return something
        switch (returnDescriptor) {
            case "V" -> mc.returnVoid();
            case "Z" -> mc.returnValue(mc.load(false));
            case "B" -> mc.returnValue(mc.load((byte) 0));
            case "S" -> mc.returnValue(mc.load((short) 0));
            case "C" -> mc.returnValue(mc.load((char) 0));
            case "I" -> mc.returnValue(mc.load(0));
            case "J" -> mc.returnValue(mc.load(0L));
            case "F" -> mc.returnValue(mc.load(0f));
            case "D" -> mc.returnValue(mc.load(0d));
            default -> mc.returnValue(mc.loadNull());
        }
    }
}
