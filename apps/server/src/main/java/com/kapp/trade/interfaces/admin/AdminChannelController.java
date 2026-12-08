package com.kapp.trade.interfaces.admin;

import com.kapp.trade.application.dto.AdminDtos.ChannelConfigUpdateRequest;
import com.kapp.trade.application.service.AdminQueryAppService;
import com.kapp.trade.common.ApiResponse;
import com.kapp.trade.infrastructure.persistence.po.ChannelConfigPO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/v1/channels")
public class AdminChannelController {

    private final AdminQueryAppService adminQueryAppService;

    public AdminChannelController(AdminQueryAppService adminQueryAppService) {
        this.adminQueryAppService = adminQueryAppService;
    }

    @GetMapping
    public ApiResponse<List<ChannelConfigPO>> list() {
        return ApiResponse.ok(adminQueryAppService.listChannels());
    }

    @PutMapping("/{channel}")
    public ApiResponse<ChannelConfigPO> update(
            @PathVariable String channel,
            @Valid @RequestBody ChannelConfigUpdateRequest request) {
        return ApiResponse.ok(adminQueryAppService.updateChannel(channel, request));
    }
}
