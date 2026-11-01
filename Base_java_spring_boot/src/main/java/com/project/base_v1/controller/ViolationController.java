package com.project.base_v1.controller;
import com.project.base_v1.dto.request.operation.*;
import com.project.base_v1.dto.response.core.ApiResponseSever;
import com.project.base_v1.dto.response.operation.ViolationResponse;
import com.project.base_v1.enums.ViolationStatus;
import com.project.base_v1.service.ViolationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/violations") @RequiredArgsConstructor
public class ViolationController {
    private final ViolationService service;
    @PostMapping @PreAuthorize("hasAnyRole('ADMIN','STAFF')") public ApiResponseSever<ViolationResponse> create(@Valid @RequestBody CreateViolationRequest request){return ApiResponseSever.ok(service.create(request));}
    @GetMapping("/my") @PreAuthorize("hasRole('USER')") public ApiResponseSever<List<ViolationResponse>> mine(){return ApiResponseSever.ok(service.getMine());}
    @GetMapping @PreAuthorize("hasAnyRole('ADMIN','STAFF')") public ApiResponseSever<Page<ViolationResponse>> all(@RequestParam(required=false) ViolationStatus status,@ParameterObject Pageable pageable){return ApiResponseSever.ok(service.getAll(status,pageable));}
    @PatchMapping("/{id}/appeal") @PreAuthorize("hasRole('USER')") public ApiResponseSever<ViolationResponse> appeal(@PathVariable UUID id,@Valid @RequestBody AppealViolationRequest request){return ApiResponseSever.ok(service.appeal(id,request));}
    @PatchMapping("/{id}/resolve") @PreAuthorize("hasAnyRole('ADMIN','STAFF')") public ApiResponseSever<ViolationResponse> resolve(@PathVariable UUID id,@Valid @RequestBody ResolveViolationRequest request){return ApiResponseSever.ok(service.resolve(id,request));}
}
