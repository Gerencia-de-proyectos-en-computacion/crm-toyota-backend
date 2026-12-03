package com.tricore.crmtoyota.service;

import com.tricore.crmtoyota.domain.entity.InventoryMovement;
import com.tricore.crmtoyota.domain.entity.Quote;
import com.tricore.crmtoyota.domain.entity.User;
import com.tricore.crmtoyota.domain.enums.MovementType;
import com.tricore.crmtoyota.domain.enums.QuoteStatus;
import com.tricore.crmtoyota.domain.enums.Role;
import com.tricore.crmtoyota.dto.StaffDtos.*;
import com.tricore.crmtoyota.exception.BusinessRuleException;
import com.tricore.crmtoyota.exception.DuplicateResourceException;
import com.tricore.crmtoyota.exception.ResourceNotFoundException;
import com.tricore.crmtoyota.repository.InventoryMovementRepository;
import com.tricore.crmtoyota.repository.QuoteRepository;
import com.tricore.crmtoyota.repository.UserRepository;
import com.tricore.crmtoyota.security.TenantContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class StaffService {

    private static final ZoneId LIMA_ZONE = ZoneId.of("America/Lima");
    private static final DateTimeFormatter DAY_LABEL_FMT = DateTimeFormatter.ofPattern("dd/MM");

    private final UserRepository userRepository;
    private final QuoteRepository quoteRepository;
    private final InventoryMovementRepository movementRepository;
    private final PasswordEncoder passwordEncoder;

    public StaffService(
            UserRepository userRepository,
            QuoteRepository quoteRepository,
            InventoryMovementRepository movementRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.quoteRepository = quoteRepository;
        this.movementRepository = movementRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<StaffMemberResponse> listActiveStaff() {
        Long tenantId = TenantContext.resolveTenantId();
        List<User> users = userRepository.findByTenantIdAndActiveTrueOrderByRoleAscFullNameAsc(tenantId);
        List<Quote> allQuotes = quoteRepository.findByTenantIdOrderByIdDesc(tenantId);
        Map<Long, List<Quote>> soldByUser = allQuotes.stream()
                .filter(q -> q.getStatus() == QuoteStatus.APROBADA || q.getStatus() == QuoteStatus.CERRADA)
                .collect(Collectors.groupingBy(q -> q.getCreatedBy().getId()));

        return users.stream().map(u -> {
            List<Quote> userSales = soldByUser.getOrDefault(u.getId(), List.of());
            BigDecimal totalSoles = userSales.stream()
                    .map(Quote::getFinalTotalIgv)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP);
            long entries = movementRepository.countByTenantIdAndMovementTypeAndPerformedByIgnoreCase(
                    tenantId, MovementType.INGRESO_COMPRA, u.getUsername());
            return new StaffMemberResponse(
                    u.getId(),
                    u.getUsername(),
                    u.getFullName().trim(),
                    u.getStationLabel(),
                    u.getRole(),
                    u.isActive(),
                    u.getCreatedAt(),
                    userSales.size(),
                    totalSoles,
                    entries
            );
        }).toList();
    }

    @Transactional
    public StaffMemberResponse createStaff(CreateStaffRequest req) {
        Long tenantId = TenantContext.resolveTenantId();
        if (req.role() != Role.RECEPCIONISTA && req.role() != Role.ALMACEN) {
            throw new BusinessRuleException("Solo se pueden crear trabajadores con rol RECEPCIONISTA o ALMACEN.");
        }
        String cleanUsername = req.username().trim().toLowerCase(Locale.ROOT);
        if (cleanUsername.contains(" ")) {
            throw new BusinessRuleException("El nombre de usuario no puede contener espacios.");
        }
        if (userRepository.existsByUsernameIgnoreCase(cleanUsername)) {
            throw new DuplicateResourceException("Ya existe un trabajador con el usuario '" + cleanUsername + "'.");
        }

        User u = new User();
        u.setUsername(cleanUsername);
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        u.setFullName(CustomerNameFormat.normalize(req.fullName(), false));
        u.setStationLabel(req.stationLabel().trim());
        u.setRole(req.role());
        u.setActive(true);
        u.setTenantId(tenantId);
        u.setCreatedAt(OffsetDateTime.now());
        User saved = userRepository.save(u);

        return new StaffMemberResponse(
                saved.getId(),
                saved.getUsername(),
                saved.getFullName(),
                saved.getStationLabel(),
                saved.getRole(),
                saved.isActive(),
                saved.getCreatedAt(),
                0L,
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                0L
        );
    }

    @Transactional
    public void deleteStaff(Long id, String actorUsername) {
        Long tenantId = TenantContext.resolveTenantId();
        User target = userRepository.findById(id)
                .filter(u -> tenantId.equals(u.getTenantId()))
                .orElseThrow(() -> new ResourceNotFoundException("Trabajador no encontrado: " + id));
        if (target.getUsername().equalsIgnoreCase(actorUsername)) {
            throw new BusinessRuleException("No puedes eliminar tu propia cuenta de administrador.");
        }
        if (target.getRole() == Role.ADMIN || target.getRole() == Role.SUPER_ADMIN) {
            throw new BusinessRuleException("No se puede eliminar una cuenta con rol ADMIN desde este módulo.");
        }

        long quoteCount = quoteRepository.countByCreatedById(target.getId());
        if (quoteCount > 0) {
            target.setActive(false);
            userRepository.save(target);
        } else {
            userRepository.delete(target);
        }
    }

    @Transactional(readOnly = true)
    public ReceptionistSalesResponse getReceptionistDailySales(Long userId, int days) {
        Long tenantId = TenantContext.resolveTenantId();
        User user = userRepository.findById(userId)
                .filter(u -> tenantId.equals(u.getTenantId()))
                .orElseThrow(() -> new ResourceNotFoundException("Trabajador no encontrado: " + userId));
        int clampedDays = Math.max(7, Math.min(30, days));
        LocalDate today = LocalDate.now(LIMA_ZONE);
        LocalDate startDate = today.minusDays(clampedDays - 1L);

        List<Quote> userQuotes = quoteRepository.findByTenantIdAndCreatedByIdOrderByCreatedAtDesc(tenantId, userId).stream()
                .filter(q -> q.getStatus() == QuoteStatus.APROBADA || q.getStatus() == QuoteStatus.CERRADA)
                .toList();

        Map<LocalDate, Long> countByDay = new HashMap<>();
        Map<LocalDate, BigDecimal> amountByDay = new HashMap<>();

        for (Quote q : userQuotes) {
            OffsetDateTime refTime = q.getClosedAt() != null ? q.getClosedAt() : q.getUpdatedAt();
            LocalDate day = refTime.atZoneSameInstant(LIMA_ZONE).toLocalDate();
            if (!day.isBefore(startDate) && !day.isAfter(today)) {
                countByDay.merge(day, 1L, Long::sum);
                amountByDay.merge(day, q.getFinalTotalIgv(), BigDecimal::add);
            }
        }

        List<DailySalesPoint> series = new ArrayList<>();
        long totalCount = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (int i = 0; i < clampedDays; i++) {
            LocalDate d = startDate.plusDays(i);
            long count = countByDay.getOrDefault(d, 0L);
            BigDecimal amt = amountByDay.getOrDefault(d, BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            totalCount += count;
            totalAmount = totalAmount.add(amt);
            series.add(new DailySalesPoint(
                    d.toString(),
                    d.format(DAY_LABEL_FMT),
                    count,
                    amt
            ));
        }

        return new ReceptionistSalesResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName().trim(),
                clampedDays,
                totalCount,
                totalAmount.setScale(2, RoundingMode.HALF_UP),
                series
        );
    }

    @Transactional(readOnly = true)
    public List<WarehouseActivityItem> listWarehouseActivity(String username) {
        Long tenantId = TenantContext.resolveTenantId();
        List<InventoryMovement> movements = (username == null || username.isBlank())
                ? movementRepository.findTop100ByTenantIdAndMovementTypeOrderByCreatedAtDesc(tenantId, MovementType.INGRESO_COMPRA)
                : movementRepository.findTop100ByTenantIdAndMovementTypeAndPerformedByIgnoreCaseOrderByCreatedAtDesc(
                        tenantId, MovementType.INGRESO_COMPRA, username.trim());

        Map<String, String> fullNameByUsername = userRepository.findByTenantId(tenantId).stream()
                .collect(Collectors.toMap(
                        u -> u.getUsername().toLowerCase(Locale.ROOT),
                        u -> u.getFullName().trim(),
                        (a, b) -> a
                ));

        return movements.stream().map(m -> {
            String key = m.getPerformedBy() != null ? m.getPerformedBy().toLowerCase(Locale.ROOT) : "";
            String workerName = fullNameByUsername.getOrDefault(key, m.getPerformedBy());
            return new WarehouseActivityItem(
                    m.getId(),
                    m.getPerformedBy(),
                    workerName,
                    m.getPart().getSku(),
                    m.getPart().getName(),
                    m.getMovementType().name(),
                    m.getQuantityDelta(),
                    m.getStockAfter(),
                    m.getSupplierName(),
                    m.getReferenceDoc(),
                    m.getUnitCost(),
                    m.getCreatedAt()
            );
        }).toList();
    }
}
