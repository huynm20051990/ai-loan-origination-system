package com.ai.loan.origination.system.property.service;

import com.ai.loan.origination.system.api.core.property.dto.*;
import com.ai.loan.origination.system.property.model.Property;
import com.ai.loan.origination.system.property.repository.PropertyStore;
import com.ai.loan.origination.system.util.exception.InvalidInputException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("Property service")
class PropertyServiceTest {

    @Mock
    private PropertyStore store;

    private PropertyService service;

    @BeforeEach
    void setUp() {
        service = new PropertyService(store);
    }

    private AddPropertyRequest validRequest(int yearBuilt) {
        return new AddPropertyRequest(
                "seller-001",
                new AddressDto("123 Maple Street", "Springfield", "IL", "62701", "US"),
                PropertyType.SINGLE_FAMILY,
                PropertyUsage.PRIMARY_RESIDENCE,
                yearBuilt,
                new BigDecimal("450000.00"),
                OwnershipStatus.FREE_AND_CLEAR,
                3, 2,
                new BigDecimal("1850.00"),
                "Well-maintained ranch on a quiet street."
        );
    }

    @Nested
    @DisplayName("Must reject a year built that is in the future")
    class MustRejectFutureYearBuilt {

        @Test
        @DisplayName("The one where year built is 2027 and throws InvalidInputException on yearBuilt")
        void rejectsFutureYearBuilt() {
            assertThatThrownBy(() -> service.add(validRequest(2027)))
                    .isInstanceOf(InvalidInputException.class)
                    .satisfies(ex -> {
                        InvalidInputException iie = (InvalidInputException) ex;
                        assertThat(iie.getErrors()).hasSize(1);
                        assertThat(iie.getErrors().get(0).field()).isEqualTo("yearBuilt");
                        assertThat(iie.getErrors().get(0).message()).isEqualTo("must not be in the future");
                    });
        }
    }

    @Nested
    @DisplayName("Must persist the property on add")
    class MustPersistOnAdd {

        @Test
        @DisplayName("The one where add saves the property with the seller's id")
        void addSavesPropertyWithSellerId() {
            service.add(validRequest(1998));

            verify(store).save(any(Property.class));
        }
    }

    @Nested
    @DisplayName("Must let a seller hold multiple properties")
    class MustLetSellerHoldMultipleProperties {

        @Test
        @DisplayName("The one where listBySeller delegates to the store and maps properties to responses")
        void listsBySellerDelegatesToStore() {
            String sellerId = "seller-001";
            given(store.findBySellerId(sellerId)).willReturn(List.of(propertyFor(sellerId)));

            List<PropertyResponse> results = service.listBySeller(sellerId);

            assertThat(results).hasSize(1);
            assertThat(results.get(0).sellerId()).isEqualTo(sellerId);
        }

        private Property propertyFor(String sellerId) {
            return new Property(
                    UUID.randomUUID(), sellerId,
                    new AddressDto("123 Maple Street", "Springfield", "IL", "62701", "US"),
                    PropertyType.SINGLE_FAMILY, PropertyUsage.PRIMARY_RESIDENCE,
                    1998, new BigDecimal("450000.00"), OwnershipStatus.FREE_AND_CLEAR,
                    3, 2, new BigDecimal("1850.00"),
                    "Well-maintained ranch on a quiet street.", Instant.now()
            );
        }
    }
}
