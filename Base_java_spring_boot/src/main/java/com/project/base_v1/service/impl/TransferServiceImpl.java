package com.project.base_v1.service.impl;

import com.project.base_v1.dto.request.operation.*;
import com.project.base_v1.dto.response.operation.TransferResponse;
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
import java.time.*;
import java.util.*;

@Service @RequiredArgsConstructor
public class TransferServiceImpl implements TransferService {
    private final TransferRequestRepository transferRepository;
    private final RoomAssignmentRepository assignmentRepository;
    private final RegistrationRepository registrationRepository;
    private final BedRepository bedRepository;
    private final RoomRepository roomRepository;
    private final ContractRepository contractRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    @Override @Transactional
    public TransferResponse create(CreateTransferRequest request) {
        User user = currentUser();
        if (transferRepository.existsByUserIdAndStatus(user.getId(), TransferStatus.PENDING))
            throw new BusinessException(ErrorCode.ACTIVE_TRANSFER_REQUEST_EXISTS);
        RoomAssignment assignment = assignmentRepository.findByUserIdAndStatus(user.getId(), AssignmentStatus.ACTIVE)
                .orElseThrow(() -> new BusinessException(ErrorCode.ASSIGNMENT_NOT_FOUND));
        Room requestedRoom = request.requestedRoomId() == null ? null : roomRepository.findById(request.requestedRoomId())
                .orElseThrow(() -> new BusinessException(ErrorCode.ROOM_NOT_FOUND));
        TransferRequest saved = transferRepository.save(TransferRequest.builder().id(UUID.randomUUID())
                .requestCode(nextCode()).user(user).fromAssignment(assignment).requestedRoom(requestedRoom)
                .reason(request.reason().trim()).status(TransferStatus.PENDING).build());
        auditLogService.log(user.getId(), AuditAction.CREATE_TRANSFER_REQUEST.name());
        return toResponse(saved);
    }

    @Override @Transactional(readOnly=true)
    public List<TransferResponse> getMine() {
        return transferRepository.findByUserIdOrderByCreatedAtDesc(currentUser().getId()).stream().map(this::toResponse).toList();
    }

    @Override @Transactional(readOnly=true)
    public Page<TransferResponse> getAll(TransferStatus status, Pageable pageable) {
        Specification<TransferRequest> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return transferRepository.findAll(spec, pageable).map(this::toResponse);
    }

    @Override @Transactional
    public TransferResponse review(UUID id, ReviewTransferRequest review) {
        TransferRequest transfer = transferRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TRANSFER_REQUEST_NOT_FOUND));
        if (transfer.getStatus() != TransferStatus.PENDING) throw new BusinessException(ErrorCode.INVALID_TRANSFER_TRANSITION);
        User staff = currentUser();
        if (!review.approved()) {
            if (review.reviewNote() == null || review.reviewNote().isBlank())
                throw new BusinessException(ErrorCode.INVALID_TRANSFER_TRANSITION);
            transfer.setStatus(TransferStatus.REJECTED);
            transfer.setReviewNote(review.reviewNote().trim());
            transfer.setReviewedBy(staff);
            transfer.setReviewedAt(Instant.now());
            TransferRequest saved = transferRepository.save(transfer);
            auditLogService.log(staff.getId(), AuditAction.REJECT_TRANSFER.name());
            notificationService.create(saved.getUser(), "Yêu cầu chuyển phòng bị từ chối",
                    saved.getReviewNote(), "TRANSFER_REJECTED", saved.getId());
            return toResponse(saved);
        }
        if (review.targetBedId() == null) throw new BusinessException(ErrorCode.BED_NOT_FOUND);
        RoomAssignment oldAssignment = assignmentRepository.findByIdForUpdate(transfer.getFromAssignment().getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.ASSIGNMENT_NOT_FOUND));
        if (oldAssignment.getStatus() != AssignmentStatus.ACTIVE) throw new BusinessException(ErrorCode.INVALID_TRANSFER_TRANSITION);
        Bed targetBed = bedRepository.findByIdForUpdate(review.targetBedId())
                .orElseThrow(() -> new BusinessException(ErrorCode.BED_NOT_FOUND));
        Room targetRoom = targetBed.getRoom();
        if (targetBed.getId().equals(oldAssignment.getBed().getId()) || !targetBed.isUsable()
                || targetRoom.getStatus() != RoomStatus.AVAILABLE || targetRoom.getCurrentOccupancy() >= targetRoom.getCapacity()
                || assignmentRepository.existsByBedIdAndStatus(targetBed.getId(), AssignmentStatus.ACTIVE))
            throw new BusinessException(ErrorCode.BED_NOT_AVAILABLE);
        if (transfer.getRequestedRoom() != null && !transfer.getRequestedRoom().getId().equals(targetRoom.getId()))
            throw new BusinessException(ErrorCode.BED_NOT_AVAILABLE);

        LocalDate today = LocalDate.now();
        LocalDate originalEndDate = oldAssignment.getEndDate();
        releaseOldAssignment(oldAssignment, today);
        Registration internalRegistration = registrationRepository.save(Registration.builder().id(UUID.randomUUID())
                .user(transfer.getUser()).requestedRoomType(targetRoom.getRoomType()).requestedGenderType(targetRoom.getGenderType())
                .preferredStartDate(today).preferredEndDate(originalEndDate)
                .reason("Chuyển phòng theo " + transfer.getRequestCode()).status(RegistrationStatus.APPROVED)
                .reviewedBy(staff).reviewedAt(Instant.now()).build());
        RoomAssignment newAssignment = assignmentRepository.save(RoomAssignment.builder().id(UUID.randomUUID())
                .registration(internalRegistration).user(transfer.getUser()).bed(targetBed).startDate(today)
                .endDate(originalEndDate).status(AssignmentStatus.ACTIVE).assignedBy(staff).build());
        targetBed.setStatus(BedStatus.OCCUPIED);
        bedRepository.save(targetBed);
        targetRoom.setCurrentOccupancy(targetRoom.getCurrentOccupancy() + 1);
        targetRoom.recalculateStatus();
        roomRepository.save(targetRoom);

        contractRepository.findByUserIdAndStatus(transfer.getUser().getId(), ContractStatus.ACTIVE).ifPresent(found -> {
            Contract contract = contractRepository.findByIdForUpdate(found.getId()).orElseThrow();
            contract.setAssignment(newAssignment);
            if (targetRoom.getPricePolicy() != null) contract.setRentalPrice(targetRoom.getPricePolicy().getPricePerMonth());
            contractRepository.save(contract);
        });
        transfer.setTargetBed(targetBed);
        transfer.setNewAssignment(newAssignment);
        transfer.setStatus(TransferStatus.APPROVED);
        transfer.setReviewNote(blankToNull(review.reviewNote()));
        transfer.setReviewedBy(staff);
        transfer.setReviewedAt(Instant.now());
        TransferRequest saved = transferRepository.save(transfer);
        auditLogService.log(staff.getId(), AuditAction.APPROVE_TRANSFER.name());
        notificationService.create(saved.getUser(), "Chuyển phòng đã được duyệt",
                "Bạn đã được chuyển đến phòng " + targetRoom.getRoomNumber() + ", giường " + targetBed.getBedNumber(),
                "TRANSFER_APPROVED", saved.getId());
        return toResponse(saved);
    }

    private void releaseOldAssignment(RoomAssignment assignment, LocalDate date) {
        assignment.setStatus(AssignmentStatus.ENDED); assignment.setEndDate(date);
        Bed oldBed = assignment.getBed(); oldBed.setStatus(BedStatus.AVAILABLE); bedRepository.save(oldBed);
        Room oldRoom = oldBed.getRoom(); oldRoom.setCurrentOccupancy(Math.max(0, oldRoom.getCurrentOccupancy()-1));
        oldRoom.recalculateStatus(); roomRepository.save(oldRoom); assignmentRepository.save(assignment);
    }
    private User currentUser() { return userRepository.findByUsername(CurrentUser.username())
            .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND)); }
    private String nextCode() { String code; do { code="CP-"+Year.now().getValue()+"-"+UUID.randomUUID().toString().substring(0,8).toUpperCase(); }
        while (transferRepository.existsByRequestCode(code)); return code; }
    private TransferResponse toResponse(TransferRequest item) {
        UserProfile profile=profileRepository.findById(item.getUser().getId()).orElse(null);
        Room oldRoom=item.getFromAssignment().getBed().getRoom();
        Bed target=item.getTargetBed();
        return new TransferResponse(item.getId(),item.getRequestCode(),item.getUser().getId(),
                profile==null?null:profile.getStudentCode(),profile==null?item.getUser().getUsername():profile.getFullName(),
                item.getFromAssignment().getId(),oldRoom.getRoomNumber(),item.getRequestedRoom()==null?null:item.getRequestedRoom().getId(),
                item.getRequestedRoom()==null?null:item.getRequestedRoom().getRoomNumber(),target==null?null:target.getId(),
                target==null?null:target.getRoom().getRoomNumber(),target==null?null:target.getBedNumber(),
                item.getNewAssignment()==null?null:item.getNewAssignment().getId(),item.getReason(),item.getStatus(),item.getReviewNote(),
                item.getReviewedBy()==null?null:item.getReviewedBy().getUsername(),item.getReviewedAt(),item.getCreatedAt());
    }
    private String blankToNull(String value) { return value==null||value.isBlank()?null:value.trim(); }
}
