package edu.niit.rcyc.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.niit.rcyc.user.dto.AuditRequest;
import edu.niit.rcyc.user.entity.SysAuditLog;
import edu.niit.rcyc.user.mapper.SysAuditLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final SysAuditLogMapper auditLogMapper;

    public void record(AuditRequest request) {
        SysAuditLog log = new SysAuditLog();
        log.setUserId(request.getUserId());
        log.setUsername(request.getUsername());
        log.setAction(request.getAction());
        log.setTarget(request.getTarget());
        log.setResult(request.getResult() == null ? "SUCCESS" : request.getResult());
        log.setIp(request.getIp());
        log.setDetail(request.getDetail());
        auditLogMapper.insert(log);
    }

    public Page<SysAuditLog> pageLogs(long current, long size, String username) {
        LambdaQueryWrapper<SysAuditLog> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(username)) {
            wrapper.like(SysAuditLog::getUsername, username);
        }
        wrapper.orderByDesc(SysAuditLog::getId);
        return auditLogMapper.selectPage(new Page<>(current, size), wrapper);
    }
}
