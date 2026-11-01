package com.project.base_v1.service.impl;

import com.project.base_v1.dto.request.operation.*;
import com.project.base_v1.dto.response.operation.ViolationResponse;
import com.project.base_v1.entity.*;
import com.project.base_v1.enums.*;
import com.project.base_v1.exception.*;
import com.project.base_v1.repository.*;
import com.project.base_v1.security.CurrentUser;
import com.project.base_v1.service.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.time.*;
import java.util.*;

@Service @RequiredArgsConstructor
public class ViolationServiceImpl implements ViolationService {
    private final ViolationRepository violationRepository;
    private final InvoiceRepository invoiceRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    @Override @Transactional
    public ViolationResponse create(CreateViolationRequest request){
        User staff=currentUser(); User student=userRepository.findById(request.userId())
                .filter(user->user.getRole()==UserRole.USER).orElseThrow(()->new BusinessException(ErrorCode.USER_NOT_FOUND));
        BigDecimal fine=money(request.fineAmount()); Invoice invoice=null;
        if(fine.signum()>0){
            if(request.invoiceId()==null)throw new BusinessException(ErrorCode.INVOICE_NOT_FOUND);
            invoice=invoiceRepository.findByIdForUpdate(request.invoiceId()).orElseThrow(()->new BusinessException(ErrorCode.INVOICE_NOT_FOUND));
            if(!invoice.getUser().getId().equals(student.getId()))throw new BusinessException(ErrorCode.ACCESS_DENIED);
            addFine(invoice,fine,"Phạt vi phạm nội trú: "+request.violationType().name());
        }
        Violation saved=violationRepository.save(Violation.builder().id(UUID.randomUUID()).violationCode(nextCode())
                .user(student).violationType(request.violationType()).description(request.description().trim())
                .evidenceUrl(blankToNull(request.evidenceUrl())).fineAmount(fine).invoice(invoice)
                .occurredAt(request.occurredAt()).recordedBy(staff).status(ViolationStatus.RECORDED).build());
        auditLogService.log(staff.getId(),AuditAction.CREATE_VIOLATION.name());
        notificationService.create(student,"Biên bản vi phạm mới",
                fine.signum()>0?"Bạn có biên bản vi phạm với mức phạt "+fine.toPlainString()+" đ.":"Bạn có biên bản vi phạm nội trú mới.",
                "VIOLATION_CREATED",saved.getId());
        return toResponse(saved);
    }
    @Override @Transactional(readOnly=true)
    public List<ViolationResponse> getMine(){return violationRepository.findByUserIdOrderByCreatedAtDesc(currentUser().getId()).stream().map(this::toResponse).toList();}
    @Override @Transactional(readOnly=true)
    public Page<ViolationResponse> getAll(ViolationStatus status,Pageable pageable){
        Specification<Violation> spec=(root,query,cb)->{List<Predicate> predicates=new ArrayList<>();if(status!=null)predicates.add(cb.equal(root.get("status"),status));return cb.and(predicates.toArray(Predicate[]::new));};
        return violationRepository.findAll(spec,pageable).map(this::toResponse);
    }
    @Override @Transactional
    public ViolationResponse appeal(UUID id,AppealViolationRequest request){
        User user=currentUser(); Violation violation=violationRepository.findById(id).orElseThrow(()->new BusinessException(ErrorCode.VIOLATION_NOT_FOUND));
        if(!violation.getUser().getId().equals(user.getId()))throw new BusinessException(ErrorCode.ACCESS_DENIED);
        if(violation.getStatus()!=ViolationStatus.RECORDED)throw new BusinessException(ErrorCode.INVALID_VIOLATION_TRANSITION);
        violation.setStatus(ViolationStatus.APPEALED);violation.setAppealReason(request.reason().trim());
        Violation saved=violationRepository.save(violation);auditLogService.log(user.getId(),AuditAction.APPEAL_VIOLATION.name());return toResponse(saved);
    }
    @Override @Transactional
    public ViolationResponse resolve(UUID id,ResolveViolationRequest request){
        User staff=currentUser();Violation violation=violationRepository.findById(id).orElseThrow(()->new BusinessException(ErrorCode.VIOLATION_NOT_FOUND));
        if(violation.getStatus()==ViolationStatus.RESOLVED)throw new BusinessException(ErrorCode.INVALID_VIOLATION_TRANSITION);
        violation.setStatus(ViolationStatus.RESOLVED);violation.setResolutionNote(request.resolutionNote().trim());
        violation.setResolvedBy(staff);violation.setResolvedAt(Instant.now());Violation saved=violationRepository.save(violation);
        auditLogService.log(staff.getId(),AuditAction.RESOLVE_VIOLATION.name());
        notificationService.create(saved.getUser(),"Biên bản vi phạm đã được xử lý",saved.getResolutionNote(),"VIOLATION_RESOLVED",saved.getId());return toResponse(saved);
    }
    private void addFine(Invoice invoice,BigDecimal fine,String description){
        if(invoice.getStatus()==InvoiceStatus.PAID||invoice.getStatus()==InvoiceStatus.CANCELLED)throw new BusinessException(ErrorCode.INVOICE_IMMUTABLE);
        invoice.getItems().add(InvoiceItem.builder().id(UUID.randomUUID()).invoice(invoice).itemType(InvoiceItemType.FINE)
                .description(description).quantity(new BigDecimal("1.000")).unitPrice(fine).amount(fine).build());
        invoice.setFineAmount(money(invoice.getFineAmount().add(fine)));invoice.setTotalAmount(money(invoice.getTotalAmount().add(fine)));invoiceRepository.save(invoice);
    }
    private ViolationResponse toResponse(Violation item){UserProfile p=profileRepository.findById(item.getUser().getId()).orElse(null);
        return new ViolationResponse(item.getId(),item.getViolationCode(),item.getUser().getId(),p==null?null:p.getStudentCode(),p==null?item.getUser().getUsername():p.getFullName(),
                item.getViolationType(),item.getDescription(),item.getEvidenceUrl(),item.getFineAmount(),item.getInvoice()==null?null:item.getInvoice().getId(),
                item.getInvoice()==null?null:item.getInvoice().getInvoiceCode(),item.getOccurredAt(),item.getRecordedBy().getUsername(),item.getStatus(),item.getAppealReason(),
                item.getResolutionNote(),item.getResolvedBy()==null?null:item.getResolvedBy().getUsername(),item.getResolvedAt(),item.getCreatedAt());}
    private User currentUser(){return userRepository.findByUsername(CurrentUser.username()).orElseThrow(()->new BusinessException(ErrorCode.USER_NOT_FOUND));}
    private String nextCode(){String code;do{code="VP-"+Year.now().getValue()+"-"+UUID.randomUUID().toString().substring(0,8).toUpperCase();}while(violationRepository.existsByViolationCode(code));return code;}
    private BigDecimal money(BigDecimal v){return (v==null?BigDecimal.ZERO:v).setScale(2,RoundingMode.HALF_UP);}private String blankToNull(String v){return v==null||v.isBlank()?null:v.trim();}
}
