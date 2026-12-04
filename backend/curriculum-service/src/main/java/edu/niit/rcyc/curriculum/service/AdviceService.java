package edu.niit.rcyc.curriculum.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.niit.rcyc.curriculum.common.AdviceStateMachine;
import edu.niit.rcyc.curriculum.common.BizException;
import edu.niit.rcyc.curriculum.common.PageResult;
import edu.niit.rcyc.curriculum.dto.AdviceApproveRequest;
import edu.niit.rcyc.curriculum.dto.AdviceCreateRequest;
import edu.niit.rcyc.curriculum.entity.MajorAdjustmentAdvice;
import edu.niit.rcyc.curriculum.mapper.MajorAdjustmentAdviceMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AdviceService {

    private static final int MAX_PAGE_SIZE = 200;

    private final MajorAdjustmentAdviceMapper adviceMapper;

    private final AuditService auditService;

    public AdviceService(MajorAdjustmentAdviceMapper adviceMapper, AuditService auditService) {
        this.adviceMapper = adviceMapper;
        this.auditService = auditService;
    }

    public PageResult<MajorAdjustmentAdvice> page(long page, long size, String status) {
        long safePage = page < 1 ? 1 : page;
        long safeSize = size < 1 ? 10 : Math.min(size, MAX_PAGE_SIZE);
        LambdaQueryWrapper<MajorAdjustmentAdvice> wrapper = new LambdaQueryWrapper<MajorAdjustmentAdvice>();
        if (StringUtils.hasText(status)) {
            wrapper.eq(MajorAdjustmentAdvice::getStatus, status.trim().toUpperCase());
        }
        wrapper.orderByDesc(MajorAdjustmentAdvice::getCreatedAt).orderByDesc(MajorAdjustmentAdvice::getId);
        Page<MajorAdjustmentAdvice> result =
                adviceMapper.selectPage(new Page<MajorAdjustmentAdvice>(safePage, safeSize), wrapper);
        return new PageResult<MajorAdjustmentAdvice>(result.getRecords(), result.getTotal(), safePage, safeSize);
    }

    public MajorAdjustmentAdvice getById(Long id) {
        MajorAdjustmentAdvice advice = adviceMapper.selectById(id);
        if (advice == null) {
            throw new BizException(404, "专业调整建议不存在: " + id);
        }
        return advice;
    }

    @Transactional(rollbackFor = Exception.class)
    public MajorAdjustmentAdvice create(AdviceCreateRequest request, Long submitterId, String submitterName,
                                        String ip) {
        MajorAdjustmentAdvice advice = new MajorAdjustmentAdvice();
        advice.setTitle(request.getTitle().trim());
        advice.setContent(request.getContent());
        advice.setSubmitterId(submitterId);
        advice.setSubmitterName(submitterName);
        advice.setStatus(AdviceStateMachine.PENDING);
        adviceMapper.insert(advice);

        auditService.record(submitterId, submitterName, "ADVICE_SUBMIT", "advice:" + advice.getId(),
                "SUCCESS", ip, "提交专业调整建议: " + advice.getTitle());
        return adviceMapper.selectById(advice.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public MajorAdjustmentAdvice approve(Long id, AdviceApproveRequest request, Long approverId,
                                         String approverName, String ip) {
        MajorAdjustmentAdvice current = getById(id);
        String decision = request.getDecision() == null ? null : request.getDecision().trim().toUpperCase();
        String nextStatus = AdviceStateMachine.transition(current.getStatus(), decision);
        LocalDateTime approvedAt = LocalDateTime.now();

        LambdaUpdateWrapper<MajorAdjustmentAdvice> update = new LambdaUpdateWrapper<MajorAdjustmentAdvice>()
                .eq(MajorAdjustmentAdvice::getId, id)
                .eq(MajorAdjustmentAdvice::getStatus, AdviceStateMachine.PENDING)
                .set(MajorAdjustmentAdvice::getStatus, nextStatus)
                .set(MajorAdjustmentAdvice::getApproverId, approverId)
                .set(MajorAdjustmentAdvice::getApproverName, approverName)
                .set(MajorAdjustmentAdvice::getComment, request.getComment())
                .set(MajorAdjustmentAdvice::getApprovedAt, approvedAt);
        int rows = adviceMapper.update(null, update);
        if (rows == 0) {
            throw new BizException(409, "建议已被处理，请刷新后重试");
        }

        auditService.record(approverId, approverName, "ADVICE_APPROVE", "advice:" + id,
                "SUCCESS", ip, "审批结论: " + nextStatus + "; 意见: " + nullToEmpty(request.getComment()));
        return adviceMapper.selectById(id);
    }

    public List<MajorAdjustmentAdvice> listForExport(String status) {
        LambdaQueryWrapper<MajorAdjustmentAdvice> wrapper = new LambdaQueryWrapper<MajorAdjustmentAdvice>();
        if (StringUtils.hasText(status)) {
            wrapper.eq(MajorAdjustmentAdvice::getStatus, status.trim().toUpperCase());
        }
        wrapper.orderByDesc(MajorAdjustmentAdvice::getCreatedAt).orderByDesc(MajorAdjustmentAdvice::getId);
        return adviceMapper.selectList(wrapper);
    }

    public long countByStatus(String status) {
        return adviceMapper.selectCount(new LambdaQueryWrapper<MajorAdjustmentAdvice>()
                .eq(MajorAdjustmentAdvice::getStatus, status));
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
