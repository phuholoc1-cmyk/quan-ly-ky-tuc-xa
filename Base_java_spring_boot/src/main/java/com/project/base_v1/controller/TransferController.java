package com.project.base_v1.controller;
import com.project.base_v1.dto.request.operation.*;
import com.project.base_v1.dto.response.core.ApiResponseSever;
import com.project.base_v1.dto.response.operation.TransferResponse;
import com.project.base_v1.enums.TransferStatus;
import com.project.base_v1.service.TransferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/transfers") @RequiredArgsConstructor
public class TransferController {
    private final TransferService service;
    @PostMapping @PreAuthorize("hasRole('USER')")
    public ApiResponseSever<TransferResponse> create(@Valid @RequestBody CreateTransferRequest request){return ApiResponseSever.ok(service.create(request));}
    @GetMapping("/my") @PreAuthorize("hasRole('USER')")
    public ApiResponseSever<List<TransferResponse>> mine(){return ApiResponseSever.ok(service.getMine());}
    @GetMapping @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public ApiResponseSever<Page<TransferResponse>> all(@RequestParam(required=false) TransferStatus status,@ParameterObject Pageable pageable){return ApiResponseSever.ok(service.getAll(status,pageable));}
    @PatchMapping("/{id}/review") @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public ApiResponseSever<TransferResponse> review(@PathVariable UUID id,@Valid @RequestBody ReviewTransferRequest request){return ApiResponseSever.ok(service.review(id,request));}
}
