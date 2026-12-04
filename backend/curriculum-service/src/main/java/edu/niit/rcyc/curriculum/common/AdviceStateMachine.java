package edu.niit.rcyc.curriculum.common;

/**
 * 专业调整建议状态机（AC-CUR-03）。
 * 仅允许 PENDING -> APPROVED / PENDING -> REJECTED，其余流转一律非法。
 */
public final class AdviceStateMachine {

    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    private AdviceStateMachine() {
    }

    public static boolean canApprove(String currentStatus) {
        return PENDING.equals(currentStatus);
    }

    public static boolean isValidDecision(String decision) {
        return APPROVED.equals(decision) || REJECTED.equals(decision);
    }

    /**
     * 计算审批后的目标状态，非法流转抛出 422。
     *
     * @param currentStatus 当前状态
     * @param decision      审批结论 APPROVED / REJECTED
     * @return 目标状态
     */
    public static String transition(String currentStatus, String decision) {
        if (!canApprove(currentStatus)) {
            throw new BizException(422, "当前建议状态为 " + currentStatus + "，仅 PENDING 状态可审批");
        }
        if (!isValidDecision(decision)) {
            throw new BizException(422, "非法审批结论: " + decision + "，仅支持 APPROVED / REJECTED");
        }
        return decision;
    }
}
