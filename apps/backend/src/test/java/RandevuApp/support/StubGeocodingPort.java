package RandevuApp.support;

import RandevuApp.commons.model.LocationProvider;
import RandevuApp.domain.business.dto.GeoLocationResult;
import RandevuApp.integration.location.port.IGeocodingPort;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class StubGeocodingPort implements IGeocodingPort {

    private final Map<String, Optional<GeoLocationResult>> overrides = new ConcurrentHashMap<>();
    private final AtomicBoolean returnEmptyByDefault = new AtomicBoolean(false);

    @Override
    public Optional<GeoLocationResult> getPlaceDetailsById(String externalLocationId) {
        Optional<GeoLocationResult> override = overrides.get(externalLocationId);
        if (override != null) {
            return override;
        }
        if (returnEmptyByDefault.get()) {
            return Optional.empty();
        }
        return Optional.of(GeoLocationResult.builder()
                .externalLocationId(externalLocationId)
                .provider(LocationProvider.LOCATION_IQ)
                .city("Istanbul")
                .district("Kadikoy")
                .latitude(40.9909)
                .longitude(29.0293)
                .formattedAddress("Kadikoy, Istanbul, Turkiye")
                .build());
    }

    public void stubLocation(String externalLocationId, GeoLocationResult result) {
        overrides.put(externalLocationId, Optional.ofNullable(result));
    }

    public void stubMissing(String externalLocationId) {
        overrides.put(externalLocationId, Optional.empty());
    }

    public void setReturnEmptyByDefault(boolean returnEmpty) {
        returnEmptyByDefault.set(returnEmpty);
    }

    public void reset() {
        overrides.clear();
        returnEmptyByDefault.set(false);
    }
}
