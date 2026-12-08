package com.kapp.trade.interfaces.admin;

import com.kapp.trade.application.dto.AdminDtos.*;
import com.kapp.trade.application.service.CatalogAppService;
import com.kapp.trade.common.ApiResponse;
import com.kapp.trade.common.PageResult;
import com.kapp.trade.infrastructure.persistence.po.MembershipPlanPO;
import com.kapp.trade.infrastructure.persistence.po.PlanChannelMappingPO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/v1/plans")
public class AdminPlanController {

    private final CatalogAppService catalogAppService;

    public AdminPlanController(CatalogAppService catalogAppService) {
        this.catalogAppService = catalogAppService;
    }

    @GetMapping
    public ApiResponse<PageResult<PlanWithMappings>> list(
            @RequestParam(required = false) String billingMode,
            @RequestParam(required = false) String periodType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(catalogAppService.queryAdminPlans(billingMode, periodType, status, keyword, page, pageSize));
    }

    @PostMapping
    public ApiResponse<MembershipPlanPO> create(@Valid @RequestBody PlanUpsertRequest request) {
        return ApiResponse.ok(catalogAppService.createPlan(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<MembershipPlanPO> update(@PathVariable Long id, @Valid @RequestBody PlanUpsertRequest request) {
        return ApiResponse.ok(catalogAppService.updatePlan(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<MembershipPlanPO> updateStatus(@PathVariable Long id, @Valid @RequestBody PlanStatusRequest request) {
        return ApiResponse.ok(catalogAppService.updateStatus(id, request.status()));
    }

    @GetMapping("/{id}/channel-mappings")
    public ApiResponse<List<PlanChannelMappingPO>> getChannelMappings(@PathVariable Long id) {
        return ApiResponse.ok(catalogAppService.getChannelMappings(id));
    }

    @PutMapping("/{id}/channel-mappings")
    public ApiResponse<List<PlanChannelMappingPO>> saveChannelMappings(
            @PathVariable Long id,
            @Valid @RequestBody ChannelMappingBatchRequest request) {
        return ApiResponse.ok(catalogAppService.saveChannelMappings(id, request));
    }
}
