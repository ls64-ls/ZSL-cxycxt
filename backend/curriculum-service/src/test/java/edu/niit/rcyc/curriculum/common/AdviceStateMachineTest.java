package edu.niit.rcyc.curriculum.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AC-CUR-03：教师提交、专业负责人审批的状态流转约束。
 */
class AdviceStateMachineTest {

    @Test
    void pending_to_approved_should_be_allowed_AC_CUR_03() {
        String next = AdviceStateMachine.transition(AdviceStateMachine.PENDING, "APPROVED");
        assertEquals(AdviceStateMachine.APPROVED, next);
    }

    @Test
    void pending_to_rejected_should_be_allowed_AC_CUR_03() {
        String next = AdviceStateMachine.transition(AdviceStateMachine.PENDING, "REJECTED");
        assertEquals(AdviceStateMachine.REJECTED, next);
    }

    @Test
    void approved_to_approved_should_be_rejected_AC_CUR_03() {
        assertThrows(BizException.class,
                () -> AdviceStateMachine.transition(AdviceStateMachine.APPROVED, "APPROVED"));
    }

    @Test
    void rejected_to_approved_should_be_rejected_AC_CUR_03() {
        assertThrows(BizException.class,
                () -> AdviceStateMachine.transition(AdviceStateMachine.REJECTED, "APPROVED"));
    }

    @Test
    void unknown_decision_should_be_rejected_AC_CUR_03() {
        assertThrows(BizException.class,
                () -> AdviceStateMachine.transition(AdviceStateMachine.PENDING, "PENDING"));
    }

    @Test
    void pending_status_can_be_approved() {
        assertTrue(AdviceStateMachine.canApprove(AdviceStateMachine.PENDING));
    }
}
