package com.project.base_v1.controller;
import com.project.base_v1.dto.request.operation.*;
import com.project.base_v1.dto.response.core.ApiResponseSever;
import com.project.base_v1.dto.response.operation.ReturnResponse;
import com.project.base_v1.enums.ReturnStatus;
import com.project.base_v1.service.ReturnService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/returns") @RequiredArgsConstructor
public class ReturnController {
    private final ReturnService service;
    @PostMapping @PreAuthorize("hasRole('USER')") public ApiResponseSever<ReturnResponse> create(@Valid @RequestBody CreateReturnRequest request){return ApiResponseSever.ok(service.create(request));}
    @GetMapping("/my") @PreAuthorize("hasRole('USER')") public ApiResponseSever<List<ReturnResponse>> mine(){return ApiResponseSever.ok(service.getMine());}
    @GetMapping @PreAuthorize("hasAnyRole('ADMIN','STAFF')") public ApiResponseSever<Page<ReturnResponse>> all(@RequestParam(required=false) ReturnStatus status,@ParameterObject Pageable pageable){return ApiResponseSever.ok(service.getAll(status,pageable));}
    @PatchMapping("/{id}/review") @PreAuthorize("hasAnyRole('ADMIN','STAFF')") public ApiResponseSever<ReturnResponse> review(@PathVariable UUID id,@Valid @RequestBody ReviewReturnRequest request){return ApiResponseSever.ok(service.review(id,request));}
}
