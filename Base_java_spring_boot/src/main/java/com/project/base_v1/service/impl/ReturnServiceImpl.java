package com.project.base_v1.service.impl;

import com.project.base_v1.dto.request.operation.*;
import com.project.base_v1.dto.response.operation.ReturnResponse;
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
public class ReturnServiceImpl implements ReturnService {
    private final ReturnRequestRepository returnRepository;
    private final RoomAssignmentRepository assignmentRepository;
    private final ContractRepository contractRepository;
    private final InvoiceRepository invoiceRepository;
    private final BedRepository bedRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    @Override @Transactional
    public ReturnResponse create(CreateReturnRequest request) {
        User user=currentUser();
        if(returnRepository.existsByUserIdAndStatusIn(user.getId(),List.of(ReturnStatus.PENDING,ReturnStatus.DEBT_PENDING)))
            throw new BusinessException(ErrorCode.ACTIVE_RETURN_REQUEST_EXISTS);
        RoomAssignment assignment=assignmentRepository.findByUserIdAndStatus(user.getId(),AssignmentStatus.ACTIVE)
                .orElseThrow(()->new BusinessException(ErrorCode.ASSIGNMENT_NOT_FOUND));
        Contract contract=contractRepository.findByUserIdAndStatus(user.getId(),ContractStatus.ACTIVE)
                .orElseThrow(()->new BusinessException(ErrorCode.CONTRACT_NOT_FOUND));
        ReturnRequest saved=returnRepository.save(ReturnRequest.builder().id(UUID.randomUUID()).requestCode(nextCode())
                .user(user).assignment(assignment).contract(contract).requestedReturnDate(request.requestedReturnDate())
                .reason(blankToNull(request.reason())).status(ReturnStatus.PENDING).build());
        auditLogService.log(user.getId(),AuditAction.CREATE_RETURN_REQUEST.name());
        return toResponse(saved);
    }

    @Override @Transactional(readOnly=true)
    public List<ReturnResponse> getMine(){return returnRepository.findByUserIdOrderByCreatedAtDesc(currentUser().getId()).stream().map(this::toResponse).toList();}

    @Override @Transactional(readOnly=true)
    public Page<ReturnResponse> getAll(ReturnStatus status,Pageable pageable){
        Specification<ReturnRequest> spec=(root,query,cb)->{
            List<Predicate> predicates=new ArrayList<>(); if(status!=null)predicates.add(cb.equal(root.get("status"),status));
            return cb.and(predicates.toArray(Predicate[]::new));};
        return returnRepository.findAll(spec,pageable).map(this::toResponse);
    }

    @Override @Transactional
    public ReturnResponse review(UUID id,ReviewReturnRequest review){
        ReturnRequest item=returnRepository.findByIdForUpdate(id).orElseThrow(()->new BusinessException(ErrorCode.RETURN_REQUEST_NOT_FOUND));
        if(item.getStatus()!=ReturnStatus.PENDING&&item.getStatus()!=ReturnStatus.DEBT_PENDING)
            throw new BusinessException(ErrorCode.INVALID_RETURN_TRANSITION);
        User staff=currentUser();
        if(!review.approved()){
            if(item.getStatus()!=ReturnStatus.PENDING||review.reviewNote()==null||review.reviewNote().isBlank())
                throw new BusinessException(ErrorCode.INVALID_RETURN_TRANSITION);
            item.setStatus(ReturnStatus.REJECTED); item.setReviewNote(review.reviewNote().trim());
            item.setReviewedBy(staff); item.setReviewedAt(Instant.now());
            ReturnRequest saved=returnRepository.save(item); auditLogService.log(staff.getId(),AuditAction.REJECT_RETURN.name());
            notificationService.create(saved.getUser(),"Yêu cầu trả phòng bị từ chối",saved.getReviewNote(),"RETURN_REJECTED",saved.getId());
            return toResponse(saved);
        }
        if(item.getStatus()==ReturnStatus.PENDING&&item.getAdditionalCharge().signum()==0&&orZero(review.additionalCharge()).signum()>0){
            if(review.chargeInvoiceId()==null)throw new BusinessException(ErrorCode.INVOICE_NOT_FOUND);
            Invoice invoice=invoiceRepository.findByIdForUpdate(review.chargeInvoiceId())
                    .orElseThrow(()->new BusinessException(ErrorCode.INVOICE_NOT_FOUND));
            if(!invoice.getUser().getId().equals(item.getUser().getId()))throw new BusinessException(ErrorCode.ACCESS_DENIED);
            addCharge(invoice,review.additionalCharge(),"Phí phát sinh khi kiểm tra trả phòng");
            item.setAdditionalCharge(money(review.additionalCharge())); item.setChargeInvoice(invoice);
        }
        item.setInspectionNote(blankToNull(review.inspectionNote())); item.setReviewNote(blankToNull(review.reviewNote()));
        item.setReviewedBy(staff); item.setReviewedAt(Instant.now());
        BigDecimal debt=invoiceRepository.sumOutstandingByUserId(item.getUser().getId());
        if(debt!=null&&debt.signum()>0){
            item.setStatus(ReturnStatus.DEBT_PENDING); ReturnRequest saved=returnRepository.save(item);
            auditLogService.log(staff.getId(),AuditAction.PROCESS_RETURN.name());
            notificationService.create(saved.getUser(),"Trả phòng đang chờ thanh toán",
                    "Bạn còn công nợ "+money(debt).toPlainString()+" đ trước khi hoàn tất trả phòng.","RETURN_DEBT_PENDING",saved.getId());
            return toResponse(saved);
        }
        RoomAssignment assignment=assignmentRepository.findByIdForUpdate(item.getAssignment().getId())
                .orElseThrow(()->new BusinessException(ErrorCode.ASSIGNMENT_NOT_FOUND));
        Contract contract=contractRepository.findByIdForUpdate(item.getContract().getId())
                .orElseThrow(()->new BusinessException(ErrorCode.CONTRACT_NOT_FOUND));
        if(assignment.getStatus()!=AssignmentStatus.ACTIVE||contract.getStatus()!=ContractStatus.ACTIVE)
            throw new BusinessException(ErrorCode.INVALID_RETURN_TRANSITION);
        LocalDate completedDate=LocalDate.now();
        assignment.setStatus(AssignmentStatus.ENDED); assignment.setEndDate(completedDate); assignmentRepository.save(assignment);
        Bed bed=assignment.getBed(); bed.setStatus(BedStatus.AVAILABLE); bedRepository.save(bed);
        Room room=bed.getRoom(); room.setCurrentOccupancy(Math.max(0,room.getCurrentOccupancy()-1)); room.recalculateStatus(); roomRepository.save(room);
        contract.setStatus(ContractStatus.TERMINATED); contract.setTerminatedAt(Instant.now()); contract.setTerminatedBy(staff);
        contract.setTerminationReason("Hoàn tất "+item.getRequestCode()); contractRepository.save(contract);
        item.setStatus(ReturnStatus.COMPLETED); item.setCompletedAt(Instant.now()); ReturnRequest saved=returnRepository.save(item);
        auditLogService.log(staff.getId(),AuditAction.COMPLETE_RETURN.name());
        notificationService.create(saved.getUser(),"Trả phòng đã hoàn tất",
                "Hợp đồng đã thanh lý và giường đã được giải phóng.","RETURN_COMPLETED",saved.getId());
        return toResponse(saved);
    }

    private void addCharge(Invoice invoice,BigDecimal charge,String description){
        if(invoice.getStatus()==InvoiceStatus.PAID||invoice.getStatus()==InvoiceStatus.CANCELLED)
            throw new BusinessException(ErrorCode.INVOICE_IMMUTABLE);
        BigDecimal amount=money(charge);
        invoice.getItems().add(InvoiceItem.builder().id(UUID.randomUUID()).invoice(invoice).itemType(InvoiceItemType.FINE)
                .description(description).quantity(new BigDecimal("1.000")).unitPrice(amount).amount(amount).build());
        invoice.setFineAmount(money(invoice.getFineAmount().add(amount)));
        invoice.setTotalAmount(money(invoice.getTotalAmount().add(amount)));
        invoiceRepository.save(invoice);
    }
    private ReturnResponse toResponse(ReturnRequest item){
        UserProfile profile=profileRepository.findById(item.getUser().getId()).orElse(null);
        BigDecimal debt=invoiceRepository.sumOutstandingByUserId(item.getUser().getId());
        return new ReturnResponse(item.getId(),item.getRequestCode(),item.getUser().getId(),profile==null?null:profile.getStudentCode(),
                profile==null?item.getUser().getUsername():profile.getFullName(),item.getAssignment().getId(),
                item.getAssignment().getBed().getRoom().getRoomNumber(),item.getContract().getId(),item.getContract().getContractCode(),
                item.getRequestedReturnDate(),item.getReason(),item.getStatus(),item.getInspectionNote(),item.getAdditionalCharge(),
                item.getChargeInvoice()==null?null:item.getChargeInvoice().getId(),debt==null?BigDecimal.ZERO:money(debt),item.getReviewNote(),
                item.getReviewedBy()==null?null:item.getReviewedBy().getUsername(),item.getReviewedAt(),item.getCompletedAt(),item.getCreatedAt());
    }
    private User currentUser(){return userRepository.findByUsername(CurrentUser.username()).orElseThrow(()->new BusinessException(ErrorCode.USER_NOT_FOUND));}
    private String nextCode(){String code;do{code="TP-"+Year.now().getValue()+"-"+UUID.randomUUID().toString().substring(0,8).toUpperCase();}while(returnRepository.existsByRequestCode(code));return code;}
    private BigDecimal money(BigDecimal value){return orZero(value).setScale(2,RoundingMode.HALF_UP);} private BigDecimal orZero(BigDecimal value){return value==null?BigDecimal.ZERO:value;}
    private String blankToNull(String value){return value==null||value.isBlank()?null:value.trim();}
}
