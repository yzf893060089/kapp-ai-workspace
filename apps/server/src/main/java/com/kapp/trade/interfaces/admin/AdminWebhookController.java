package com.kapp.trade.interfaces.admin;

import com.kapp.trade.application.service.WebhookAppService;
import com.kapp.trade.common.ApiResponse;
import com.kapp.trade.common.PageResult;
import com.kapp.trade.infrastructure.persistence.po.ChannelWebhookLogPO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/v1/webhooks")
public class AdminWebhookController {

    private final WebhookAppService webhookAppService;

    public AdminWebhookController(WebhookAppService webhookAppService) {
        this.webhookAppService = webhookAppService;
    }

    @GetMapping
    public ApiResponse<PageResult<ChannelWebhookLogPO>> list(
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) String processStatus,
            @RequestParam(required = false) String orderNo,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(webhookAppService.queryLogs(channel, processStatus, orderNo, page, pageSize));
    }

    @PostMapping("/{id}/replay")
    public ApiResponse<Map<String, Object>> replay(@PathVariable Long id) {
        return ApiResponse.ok(webhookAppService.replay(id));
    }
}
