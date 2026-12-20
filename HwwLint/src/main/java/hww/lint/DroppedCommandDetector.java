package hww.lint;

import com.android.tools.lint.client.api.UElementHandler;
import com.android.tools.lint.detector.api.Category;
import com.android.tools.lint.detector.api.Detector;
import com.android.tools.lint.detector.api.Implementation;
import com.android.tools.lint.detector.api.Issue;
import com.android.tools.lint.detector.api.JavaContext;
import com.android.tools.lint.detector.api.Scope;
import com.android.tools.lint.detector.api.Severity;
import com.android.tools.lint.detector.api.SourceCodeScanner;
import com.intellij.psi.PsiCapturedWildcardType;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiClassType;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiExpression;
import com.intellij.psi.PsiLambdaExpression;
import com.intellij.psi.PsiMethodCallExpression;
import com.intellij.psi.PsiMethodReferenceExpression;
import com.intellij.psi.PsiMethodReferenceUtil;
import com.intellij.psi.PsiNewExpression;
import com.intellij.psi.PsiType;
import com.intellij.psi.PsiTypeParameter;
import com.intellij.psi.PsiWildcardType;

import org.jetbrains.uast.UCallableReferenceExpression;
import org.jetbrains.uast.UElement;
import org.jetbrains.uast.ULambdaExpression;

import java.util.Arrays;
import java.util.List;

/**
 * Android lint counterpart of {@code DroppedCommandCheck} in HwwChecks. Reports a lambda or method reference
 * that makes a command where its code is run as it is, so the command never runs. Keep the detection rules
 * and diagnostics consistent with the annotation processor. Lint handles
 * {@code @SuppressWarnings("HwwDroppedCommand")} directly.
 */
public final class DroppedCommandDetector extends Detector implements SourceCodeScanner {
    /** What code is passed as, and also the type of everything that can be run: {@code Command} extends it. */
    private static final String ACTION = "dev.cjomaa.hww.commands.Action";
    private static final String RUNNABLE = "java.lang.Runnable";

    /** Code longer than this is left out of the message, as in {@code DroppedCommandCheck}. */
    private static final int LONGEST_QUOTED_CODE = 60;

    public static final Issue ISSUE = Issue.create(
            "HwwDroppedCommand",
            "Command made but never run",
            "Code passed where HWW runs an action is run as it is. Code that only makes a command, such as "
                    + "`() -> lift.moveTo(28)`, makes it and throws it away, so the lift never moves. Use the command "
                    + "directly:\n"
                    + "```\n"
                    + "sequence(lift.moveTo(28), claw::open)\n"
                    + "```\n"
                    + "Code that does the work itself is fine: `claw::open`, `() -> lift.setTarget(28)`.",
            Category.CORRECTNESS, 10, Severity.ERROR,
            new Implementation(DroppedCommandDetector.class, Scope.JAVA_FILE_SCOPE));

    @Override
    public List<Class<? extends UElement>> getApplicableUastTypes() {
        return Arrays.asList(ULambdaExpression.class, UCallableReferenceExpression.class);
    }

    @Override
    public UElementHandler createUastHandler(JavaContext context) {
        return new UElementHandler() {
            @Override
            public void visitLambdaExpression(ULambdaExpression node) {
                PsiElement source = node.getSourcePsi();
                if (!(source instanceof PsiLambdaExpression)) {
                    return;
                }
                PsiLambdaExpression lambda = (PsiLambdaExpression) source;
                PsiElement body = lambda.getBody();
                boolean makesAValue = body instanceof PsiMethodCallExpression || body instanceof PsiNewExpression;
                if (makesAValue && isRunAsItIs(lambda.getFunctionalInterfaceType())
                        && isCommand(context, ((PsiExpression) body).getType())) {
                    String made = body.getText();
                    context.report(ISSUE, node, context.getLocation(node), quotable(made)
                            ? "`" + made + "` makes a command, but nothing runs it. Use it directly: `" + made
                                    + "`, not `() -> " + made + "`."
                            : "This lambda makes a command, but nothing runs it. Use the command directly, without the `() ->`.");
                }
            }

            @Override
            public void visitCallableReferenceExpression(UCallableReferenceExpression node) {
                PsiElement source = node.getSourcePsi();
                if (!(source instanceof PsiMethodReferenceExpression)) {
                    return;
                }
                PsiMethodReferenceExpression reference = (PsiMethodReferenceExpression) source;
                if (isRunAsItIs(reference.getFunctionalInterfaceType())
                        && isCommand(context, PsiMethodReferenceUtil.getMethodReferenceReturnType(reference))) {
                    String text = reference.getText();
                    context.report(ISSUE, node, context.getLocation(node), quotable(text)
                            ? "`" + text + "` makes a command, but nothing runs it. Use it directly: `" + asCall(reference)
                                    + "`, not `" + text + "`."
                            : "This method reference makes a command, but nothing runs it. Call the method and use its command.");
                }
            }
        };
    }

    /** @return whether a lambda or reference with this type is used as an {@code Action} or a {@code Runnable}. */
    private static boolean isRunAsItIs(PsiType target) {
        PsiClass type = target instanceof PsiClassType ? ((PsiClassType) target).resolve() : null;
        String name = type == null ? null : type.getQualifiedName();
        return ACTION.equals(name) || RUNNABLE.equals(name);
    }

    private static boolean isCommand(JavaContext context, PsiType type) {
        if (type instanceof PsiCapturedWildcardType) {
            return isCommand(context, ((PsiCapturedWildcardType) type).getUpperBound());
        }
        if (type instanceof PsiWildcardType) {
            return isCommand(context, ((PsiWildcardType) type).getExtendsBound());
        }
        return type instanceof PsiClassType && isCommand(context, ((PsiClassType) type).resolve());
    }

    private static boolean isCommand(JavaContext context, PsiClass type) {
        if (type instanceof PsiTypeParameter) {
            for (PsiClassType bound : ((PsiTypeParameter) type).getExtendsListTypes()) {
                if (isCommand(context, bound)) {
                    return true;
                }
            }
            return false;
        }
        return type != null && context.getEvaluator().inheritsFrom(type, ACTION, false);
    }

    private static boolean quotable(String code) {
        return code.length() <= LONGEST_QUOTED_CODE && code.indexOf('\n') < 0;
    }

    /** @return the call that {@code reference} stands for: {@code this::score} is {@code score()}. */
    private static String asCall(PsiMethodReferenceExpression reference) {
        PsiElement qualifier = reference.getQualifier();
        String owner = qualifier == null ? "" : qualifier.getText();
        if (reference.isConstructor()) {
            return "new " + owner + "()";
        }
        return (owner.isEmpty() || owner.equals("this") ? "" : owner + ".") + reference.getReferenceName() + "()";
    }
}
