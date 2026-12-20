package hww.checks;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.LambdaExpressionTree;
import com.sun.source.tree.MemberReferenceTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TaskEvent;
import com.sun.source.util.TaskListener;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.Trees;

import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import javax.tools.Diagnostic;

/**
 * Reports code that makes a command and throws it away. Code passed where HWW expects an {@code Action} or
 * a {@code Runnable} is run as it is, so code that only calls a method returning a command never runs that
 * command.
 * <pre>{@code
 * schedule(sequence(
 *         () -> lift.moveTo(28),     // makes the command; nothing runs it
 *         claw::open));
 * }</pre>
 * The compiler reports it at the source line.
 * <pre>
 * MyTeleOp.java:2: error: lift.moveTo(28) makes a command, but nothing runs it. Use it directly: lift.moveTo(28), not () -> lift.moveTo(28).
 * </pre>
 * The check covers every class in the module being compiled. It reports a lambda whose whole body is one
 * method call or {@code new} expression of a command type (any {@code Action}), and a method reference to
 * a method or constructor that makes one, when the lambda or reference is used as an {@code Action} or a
 * {@code Runnable}. It doesn't report a lambda that keeps the command, such as
 * {@code () -> stored = lift.moveTo(28)}, a lambda with a block body, or a statement that drops a command
 * outside a lambda.
 * <p>
 * It reads the compiler's own finished analysis of each class, so it adds no analysis of its own and never
 * sees code the compiler hasn't resolved.
 * <p>
 * {@code @SuppressWarnings("HwwDroppedCommand")} suppresses the check on a field, method, or class. Keep the
 * detection rules and diagnostics consistent with {@code DroppedCommandDetector} in HwwLint.
 */
@SupportedAnnotationTypes("*")
public final class DroppedCommandCheck extends AbstractProcessor {
    /** Suppression ID shared with HwwLint. Use {@code @SuppressWarnings("HwwDroppedCommand")}. */
    private static final String ID = "HwwDroppedCommand";

    /** What code is passed as, and also the type of everything that can be run: {@code Command} extends it. */
    private static final String ACTION = "dev.cjomaa.hww.commands.Action";
    private static final String RUNNABLE = "java.lang.Runnable";

    /** Code longer than this is left out of the message. */
    private static final int LONGEST_QUOTED_CODE = 60;

    private Trees trees;
    private Types types;
    private Elements elements;
    private boolean warnedAboutFailure;
    private final Set<Tree> reported = Collections.newSetFromMap(new IdentityHashMap<>());

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public synchronized void init(ProcessingEnvironment environment) {
        super.init(environment);
        try {
            trees = Trees.instance(environment);
            types = environment.getTypeUtils();
            elements = environment.getElementUtils();
            JavacTask.instance(environment).addTaskListener(new AfterAnalysis());
        } catch (RuntimeException | LinkageError e) {
            // Not javac, or javac behind a wrapper. A check must never be the reason a build fails.
            trees = null;
            environment.getMessager().printMessage(Diagnostic.Kind.NOTE,
                    "HWW's dropped-command check is off for this build, because the compiler's source trees aren't available: " + e);
        }
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment round) {
        return false;   // claims no annotations; the work happens in AfterAnalysis
    }

    /** Scans each class once the compiler has worked out its types. */
    private final class AfterAnalysis implements TaskListener {
        @Override
        public void finished(TaskEvent event) {
            if (event.getKind() != TaskEvent.Kind.ANALYZE || event.getTypeElement() == null) {
                return;
            }
            try {
                TypeElement action = elements.getTypeElement(ACTION);
                TreePath path = trees.getPath(event.getTypeElement());
                if (action != null && path != null) {
                    new Finder(path.getCompilationUnit(), types.erasure(action.asType())).scan(path, null);
                }
            } catch (RuntimeException e) {
                // An exception here would stop the compiler, so it must not leave this method.
                if (!warnedAboutFailure) {
                    warnedAboutFailure = true;
                    processingEnv.getMessager().printMessage(Diagnostic.Kind.WARNING,
                            "HWW's dropped-command check couldn't read " + event.getTypeElement() + " and skipped it: " + e);
                }
            }
        }
    }

    /** Reports each lambda and method reference that makes a command where code is run as it is. */
    private final class Finder extends TreePathScanner<Void, Void> {
        private final CompilationUnitTree file;
        private final TypeMirror action;

        Finder(CompilationUnitTree file, TypeMirror action) {
            this.file = file;
            this.action = action;
        }

        @Override
        public Void visitLambdaExpression(LambdaExpressionTree node, Void unused) {
            Tree body = node.getBody();
            boolean makesAValue = body.getKind() == Tree.Kind.METHOD_INVOCATION || body.getKind() == Tree.Kind.NEW_CLASS;
            if (node.getBodyKind() == LambdaExpressionTree.BodyKind.EXPRESSION && makesAValue
                    && isRunAsItIs(getCurrentPath())
                    && isCommand(trees.getTypeMirror(new TreePath(getCurrentPath(), body)))) {
                String made = body.toString();
                report(node, quotable(made)
                        ? made + " makes a command, but nothing runs it. Use it directly: " + made + ", not () -> " + made + "."
                        : "This lambda makes a command, but nothing runs it. Use the command directly, without the () ->.");
            }
            return super.visitLambdaExpression(node, unused);   // a lambda inside this one gets its own turn
        }

        @Override
        public Void visitMemberReference(MemberReferenceTree node, Void unused) {
            if (isRunAsItIs(getCurrentPath()) && isCommand(madeBy(node))) {
                String reference = node.toString();
                String call = asCall(node);
                report(node, quotable(reference)
                        ? reference + " makes a command, but nothing runs it. Use it directly: " + call + ", not " + reference + "."
                        : "This method reference makes a command, but nothing runs it. Call the method and use its command.");
            }
            return super.visitMemberReference(node, unused);
        }

        /** @return whether the lambda or reference at {@code path} is used as an {@code Action} or a {@code Runnable}. */
        private boolean isRunAsItIs(TreePath path) {
            TypeMirror target = trees.getTypeMirror(path);
            if (target == null || target.getKind() != TypeKind.DECLARED) {
                return false;
            }
            Element element = ((DeclaredType) target).asElement();
            if (!(element instanceof TypeElement)) {
                return false;
            }
            CharSequence name = ((TypeElement) element).getQualifiedName();
            return name.toString().equals(ACTION) || name.toString().equals(RUNNABLE);
        }

        /** Resolve the method on its receiver so {@code score::get} on a {@code Supplier<Command>} returns {@code Command}. */
        private TypeMirror madeBy(MemberReferenceTree reference) {
            TreePath path = getCurrentPath();
            Element target = trees.getElement(path);
            if (!(target instanceof ExecutableElement)) {
                return null;
            }
            if (target.getKind() == ElementKind.CONSTRUCTOR) {
                return target.getEnclosingElement().asType();
            }
            TypeMirror receiver = trees.getTypeMirror(new TreePath(path, reference.getQualifierExpression()));
            while (receiver != null && receiver.getKind() == TypeKind.TYPEVAR) {
                receiver = ((TypeVariable) receiver).getUpperBound();
            }
            if (receiver != null && receiver.getKind() == TypeKind.DECLARED) {
                DeclaredType owner = (DeclaredType) types.capture(receiver);
                return ((ExecutableType) types.asMemberOf(owner, target)).getReturnType();
            }
            return ((ExecutableElement) target).getReturnType();
        }

        private boolean isCommand(TypeMirror type) {
            if (type == null || (type.getKind() != TypeKind.DECLARED && type.getKind() != TypeKind.TYPEVAR)) {
                return false;   // void, a primitive, or something the compiler couldn't resolve
            }
            return types.isAssignable(types.erasure(type), action);
        }

        private void report(Tree node, String message) {
            if (isSuppressed(getCurrentPath()) || !reported.add(node)) {
                return;   // turned off, or a nested class's own turn has already covered it
            }
            trees.printMessage(Diagnostic.Kind.ERROR, message, node, file);
        }
    }

    private static boolean quotable(String code) {
        return code.length() <= LONGEST_QUOTED_CODE && code.indexOf('\n') < 0;
    }

    /** @return the call that {@code reference} stands for: {@code this::score} is {@code score()}. */
    private static String asCall(MemberReferenceTree reference) {
        String owner = reference.getQualifierExpression().toString();
        if (reference.getMode() == MemberReferenceTree.ReferenceMode.NEW) {
            return "new " + owner + "()";
        }
        return (owner.equals("this") ? "" : owner + ".") + reference.getName() + "()";
    }

    /** @return whether the field, method or class around {@code path} is marked {@code @SuppressWarnings("HwwDroppedCommand")}. */
    private boolean isSuppressed(TreePath path) {
        for (TreePath at = path; at != null; at = at.getParentPath()) {
            Tree tree = at.getLeaf();
            if (tree instanceof VariableTree || tree instanceof MethodTree || tree instanceof ClassTree) {
                Element element = trees.getElement(at);
                SuppressWarnings suppressed = element == null ? null : element.getAnnotation(SuppressWarnings.class);
                if (suppressed != null && Arrays.asList(suppressed.value()).contains(ID)) {
                    return true;
                }
            }
        }
        return false;
    }
}
