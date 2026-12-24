package RandevuApp.domain.subscription.service;

import RandevuApp.domain.subscription.model.EntitlementKey;
import RandevuApp.domain.subscription.model.PlanEntitlement;
import RandevuApp.domain.subscription.model.SubscriptionPlan;
import RandevuApp.domain.subscription.model.SubscriptionPlanStatus;
import RandevuApp.domain.subscription.repository.PlanEntitlementRepository;
import RandevuApp.domain.subscription.service.impl.PlanEntitlementDomainServiceImpl;
import RandevuApp.domain.subscription.service.params.CreatePlanEntitlementParams;
import RandevuApp.domain.subscription.service.params.UpdatePlanEntitlementParams;
import RandevuApp.exceptions.client.ConflictException;
import RandevuApp.exceptions.client.InvalidInputException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlanEntitlementDomainServiceTest {

    @Mock
    private PlanEntitlementRepository planEntitlementRepository;

    @InjectMocks
    private PlanEntitlementDomainServiceImpl planEntitlementDomainService;

    @Test
    void createsValidNumericUnlimitedAndDisabledEntitlementsOnDraftAndPublishedPlans() {
        SubscriptionPlan draftPlan = planWithStatus(1L, SubscriptionPlanStatus.DRAFT);
        SubscriptionPlan publishedPlan = planWithStatus(2L, SubscriptionPlanStatus.PUBLISHED);

        when(planEntitlementRepository.existsByPlanIdAndEntitlementKey(1L, EntitlementKey.MAX_STAFF)).thenReturn(false);
        when(planEntitlementRepository.existsByPlanIdAndEntitlementKey(2L, EntitlementKey.MONTHLY_APPOINTMENTS)).thenReturn(false);
        when(planEntitlementRepository.existsByPlanIdAndEntitlementKey(2L, EntitlementKey.MONTHLY_REMINDER_SMS)).thenReturn(false);

        PlanEntitlement numeric = planEntitlementDomainService.createEntity(
                draftPlan,
                new CreatePlanEntitlementParams(EntitlementKey.MAX_STAFF, 5L, null, null)
        );
        assertThat(numeric.getEntitlementKey()).isEqualTo(EntitlementKey.MAX_STAFF);
        assertThat(numeric.getLimitValue()).isEqualTo(5L);
        assertThat(numeric.isUnlimited()).isFalse();
        assertThat(numeric.isEnabled()).isTrue();

        PlanEntitlement unlimited = planEntitlementDomainService.createEntity(
                publishedPlan,
                new CreatePlanEntitlementParams(EntitlementKey.MONTHLY_APPOINTMENTS, null, true, true)
        );
        assertThat(unlimited.getLimitValue()).isNull();
        assertThat(unlimited.isUnlimited()).isTrue();
        assertThat(unlimited.isEnabled()).isTrue();

        PlanEntitlement disabled = planEntitlementDomainService.createEntity(
                publishedPlan,
                new CreatePlanEntitlementParams(EntitlementKey.MONTHLY_REMINDER_SMS, null, false, false)
        );
        assertThat(disabled.getLimitValue()).isNull();
        assertThat(disabled.isUnlimited()).isFalse();
        assertThat(disabled.isEnabled()).isFalse();
    }

    @Test
    void rejectsDuplicateEntitlementKeyOnSamePlan() {
        SubscriptionPlan plan = planWithStatus(10L, SubscriptionPlanStatus.DRAFT);
        when(planEntitlementRepository.existsByPlanIdAndEntitlementKey(10L, EntitlementKey.MAX_STAFF)).thenReturn(true);

        assertThatThrownBy(() -> planEntitlementDomainService.createEntity(
                plan,
                new CreatePlanEntitlementParams(EntitlementKey.MAX_STAFF, 10L, false, true)
        )).isInstanceOf(ConflictException.class);
    }

    @Test
    void rejectsNegativeLimitAndContradictoryCombinations() {
        SubscriptionPlan plan = planWithStatus(11L, SubscriptionPlanStatus.DRAFT);

        assertThatThrownBy(() -> planEntitlementDomainService.createEntity(
                plan,
                new CreatePlanEntitlementParams(EntitlementKey.MAX_STAFF, -1L, false, true)
        )).isInstanceOf(InvalidInputException.class);

        assertThatThrownBy(() -> planEntitlementDomainService.createEntity(
                plan,
                new CreatePlanEntitlementParams(EntitlementKey.MAX_STAFF, 5L, true, true)
        )).isInstanceOf(InvalidInputException.class);

        assertThatThrownBy(() -> planEntitlementDomainService.createEntity(
                plan,
                new CreatePlanEntitlementParams(EntitlementKey.MAX_STAFF, 5L, false, false)
        )).isInstanceOf(InvalidInputException.class);

        assertThatThrownBy(() -> planEntitlementDomainService.createEntity(
                plan,
                new CreatePlanEntitlementParams(EntitlementKey.MAX_STAFF, null, true, false)
        )).isInstanceOf(InvalidInputException.class);

        assertThatThrownBy(() -> planEntitlementDomainService.createEntity(
                plan,
                new CreatePlanEntitlementParams(EntitlementKey.MAX_SERVICE_OFFERINGS, null, false, true)
        )).isInstanceOf(InvalidInputException.class);
    }

    @Test
    void allowsLiveUpdatesOnPublishedPlanIncludingSwitchingBetweenNumericUnlimitedAndDisabled() {
        SubscriptionPlan publishedPlan = planWithStatus(12L, SubscriptionPlanStatus.PUBLISHED);
        PlanEntitlement entitlement = PlanEntitlement.builder()
                .plan(publishedPlan)
                .entitlementKey(EntitlementKey.MONTHLY_REMINDER_SMS)
                .limitValue(100L)
                .unlimited(false)
                .enabled(true)
                .build();

        planEntitlementDomainService.applyUpdate(entitlement, new UpdatePlanEntitlementParams(null, true, true));
        assertThat(entitlement.getLimitValue()).isNull();
        assertThat(entitlement.isUnlimited()).isTrue();
        assertThat(entitlement.isEnabled()).isTrue();

        planEntitlementDomainService.applyUpdate(entitlement, new UpdatePlanEntitlementParams(null, false, false));
        assertThat(entitlement.getLimitValue()).isNull();
        assertThat(entitlement.isUnlimited()).isFalse();
        assertThat(entitlement.isEnabled()).isFalse();

        planEntitlementDomainService.applyUpdate(entitlement, new UpdatePlanEntitlementParams(0L, false, true));
        assertThat(entitlement.getLimitValue()).isEqualTo(0L);
        assertThat(entitlement.isUnlimited()).isFalse();
        assertThat(entitlement.isEnabled()).isTrue();
    }

    @Test
    void rejectsAddingUpdatingOrRemovingEntitlementsOnArchivedPlan() {
        SubscriptionPlan archivedPlan = planWithStatus(13L, SubscriptionPlanStatus.ARCHIVED);
        PlanEntitlement existing = PlanEntitlement.builder()
                .plan(archivedPlan)
                .entitlementKey(EntitlementKey.MAX_STAFF)
                .limitValue(5L)
                .unlimited(false)
                .enabled(true)
                .build();

        assertThatThrownBy(() -> planEntitlementDomainService.createEntity(
                archivedPlan,
                new CreatePlanEntitlementParams(EntitlementKey.MAX_STAFF, 5L, false, true)
        )).isInstanceOf(ConflictException.class);

        assertThatThrownBy(() -> planEntitlementDomainService.applyUpdate(
                existing,
                new UpdatePlanEntitlementParams(10L, false, true)
        )).isInstanceOf(ConflictException.class);

        assertThatThrownBy(() -> planEntitlementDomainService.delete(existing))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void softDeletesEntitlementOnPublishedPlan() {
        SubscriptionPlan publishedPlan = planWithStatus(14L, SubscriptionPlanStatus.PUBLISHED);
        PlanEntitlement existing = PlanEntitlement.builder()
                .plan(publishedPlan)
                .entitlementKey(EntitlementKey.MONTHLY_REMINDER_SMS)
                .limitValue(100L)
                .unlimited(false)
                .enabled(true)
                .build();

        planEntitlementDomainService.delete(existing);

        assertThat(existing.isDeleted()).isTrue();
        verify(planEntitlementRepository).saveAndFlush(existing);
    }

    private SubscriptionPlan planWithStatus(Long id, SubscriptionPlanStatus status) {
        SubscriptionPlan plan = SubscriptionPlan.builder()
                .code("PLAN_" + id)
                .name("Plan " + id)
                .status(status)
                .build();
        ReflectionTestUtils.setField(plan, "id", id);
        return plan;
    }
}
