package com.educloud.service;

import com.educloud.audit.AuditLogService;
import com.educloud.dto.department.DepartmentRequest;
import com.educloud.dto.department.DepartmentResponse;
import com.educloud.entity.Department;
import com.educloud.entity.User;
import com.educloud.exception.ConflictException;
import com.educloud.exception.ResourceNotFoundException;
import com.educloud.mapper.DepartmentMapper;
import com.educloud.repository.DepartmentRepository;
import com.educloud.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public DepartmentService(DepartmentRepository departmentRepository,
                             UserRepository userRepository,
                             AuditLogService auditLogService) {
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> listDepartments(boolean activeOnly) {
        List<Department> departments = activeOnly
                ? departmentRepository.findByActiveTrueOrderByNameAsc()
                : departmentRepository.findAll(Sort.by(Sort.Direction.ASC, "name"));
        return departments.stream().map(DepartmentMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DepartmentResponse getDepartment(Long id) {
        return DepartmentMapper.toResponse(findOrThrow(id));
    }

    @Transactional
    public DepartmentResponse createDepartment(DepartmentRequest request, Long actorUserId, String ipAddress) {
        String normalizedCode = request.code().trim().toUpperCase();
        String trimmedName = request.name().trim();

        if (departmentRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new ConflictException("Department code already exists: " + normalizedCode);
        }
        if (departmentRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new ConflictException("Department name already exists: " + trimmedName);
        }

        Department department = new Department();
        department.setCode(normalizedCode);
        department.setName(trimmedName);
        department.setDescription(trimToNull(request.description()));
        department.setActive(request.active() == null || request.active());

        Department saved = departmentRepository.save(department);
        auditLogService.record(
                findActor(actorUserId),
                "DEPARTMENT_CREATED",
                "DEPARTMENT",
                String.valueOf(saved.getId()),
                Map.of("code", saved.getCode(), "name", saved.getName()),
                ipAddress
        );
        return DepartmentMapper.toResponse(saved);
    }

    @Transactional
    public DepartmentResponse updateDepartment(Long id, DepartmentRequest request, Long actorUserId, String ipAddress) {
        Department department = findOrThrow(id);
        String normalizedCode = request.code().trim().toUpperCase();
        String trimmedName = request.name().trim();

        if (!department.getCode().equalsIgnoreCase(normalizedCode)
                && departmentRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new ConflictException("Department code already exists: " + normalizedCode);
        }
        if (!department.getName().equalsIgnoreCase(trimmedName)
                && departmentRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new ConflictException("Department name already exists: " + trimmedName);
        }

        department.setCode(normalizedCode);
        department.setName(trimmedName);
        department.setDescription(trimToNull(request.description()));
        if (request.active() != null) {
            department.setActive(request.active());
        }

        Department saved = departmentRepository.save(department);
        auditLogService.record(
                findActor(actorUserId),
                "DEPARTMENT_UPDATED",
                "DEPARTMENT",
                String.valueOf(saved.getId()),
                Map.of("code", saved.getCode(), "name", saved.getName(), "active", saved.isActive()),
                ipAddress
        );
        return DepartmentMapper.toResponse(saved);
    }

    @Transactional
    public void deactivateDepartment(Long id, Long actorUserId, String ipAddress) {
        Department department = findOrThrow(id);
        department.setActive(false);
        departmentRepository.save(department);

        auditLogService.record(
                findActor(actorUserId),
                "DEPARTMENT_DEACTIVATED",
                "DEPARTMENT",
                String.valueOf(department.getId()),
                Map.of("code", department.getCode()),
                ipAddress
        );
    }

    private Department findOrThrow(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));
    }

    private User findActor(Long actorUserId) {
        return actorUserId == null ? null : userRepository.findById(actorUserId).orElse(null);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
