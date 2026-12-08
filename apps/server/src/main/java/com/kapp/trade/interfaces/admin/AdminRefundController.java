package com.kapp.trade.interfaces.admin;

import com.kapp.trade.application.dto.AdminDtos.RefundCreateRequest;
import com.kapp.trade.application.service.RefundAppService;
import com.kapp.trade.common.ApiResponse;
import com.kapp.trade.common.PageResult;
import com.kapp.trade.infrastructure.persistence.po.RefundOrderPO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/v1/refunds")
public class AdminRefundController {

    private final RefundAppService refundAppService;

    public AdminRefundController(RefundAppService refundAppService) {
        this.refundAppService = refundAppService;
    }

    @GetMapping
    public ApiResponse<PageResult<RefundOrderPO>> list(
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) String refundStatus,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(refundAppService.queryList(orderNo, channel, refundStatus, page, pageSize));
    }

    @PostMapping
    public ApiResponse<RefundOrderPO> create(@Valid @RequestBody RefundCreateRequest request) {
        return ApiResponse.ok(refundAppService.createRefund(request));
    }
}
