package RandevuApp.domain.business.service.impl;

import RandevuApp.config.BusinessProperties;
import RandevuApp.domain.business.dto.BusinessSettingsResponse;
import RandevuApp.domain.business.dto.UpdateBusinessSettingsRequest;
import RandevuApp.domain.business.mapper.BusinessMapper;
import RandevuApp.domain.business.model.Business;
import RandevuApp.domain.business.model.BusinessSettings;
import RandevuApp.domain.business.service.IBusinessDomainService;
import RandevuApp.domain.business.service.IBusinessSettingsService;
import RandevuApp.domain.business.repository.BusinessSettingsRepository;
import RandevuApp.exceptions.client.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BusinessSettingsServiceImpl implements IBusinessSettingsService {

    private final BusinessProperties businessProperties;
    private final IBusinessDomainService businessDomainService;
    private final BusinessMapper mapper;
    private final BusinessSettingsRepository businessSettingsRepository;

    public BusinessSettings createDefaultSettings() {
        BusinessProperties.Defaults defaults = businessProperties.getDefaults();

        BusinessSettings defaultSettings = new BusinessSettings();
        defaultSettings.setSlotDurationTime(defaults.getSlotDurationTime());
        defaultSettings.setCancellationWindowHours(defaults.getCancellationWindowHours());

        return defaultSettings;
    }

    @Override
    @Transactional(readOnly = true)
    public BusinessSettingsResponse getSettingsByBusinessId(Long businessId) {
        BusinessSettings settings = businessSettingsRepository.findByBusinessId(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("BusinessSettings", "businessId", businessId));
        return mapper.businessSettingsToBusinessSettingsResponse(settings);
    }

    @Override
    @Transactional
    public BusinessSettingsResponse updateSettings(Long businessId, UpdateBusinessSettingsRequest request, Long ownerId) {
        Business business = businessDomainService.getById(businessId);
        businessDomainService.validateBusinessOwner(business, ownerId);
        BusinessSettings settings = business.getBusinessSettings();

        if (request.slotDurationTime() != null) {
            settings.setSlotDurationTime(request.slotDurationTime());
        }
        if (request.cancellationWindowHours() != null) {
            settings.setCancellationWindowHours(request.cancellationWindowHours());
        }

        businessSettingsRepository.save(settings);
        return mapper.businessSettingsToBusinessSettingsResponse(settings);
    }
}