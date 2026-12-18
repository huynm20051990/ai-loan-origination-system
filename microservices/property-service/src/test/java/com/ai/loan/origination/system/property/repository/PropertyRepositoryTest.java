package com.ai.loan.origination.system.property.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ai.loan.origination.system.api.core.property.dto.OwnershipStatus;
import com.ai.loan.origination.system.api.core.property.dto.PropertyType;
import com.ai.loan.origination.system.api.core.property.dto.PropertyUsage;
import com.ai.loan.origination.system.property.model.Property;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
@Import(PropertyStoreImpl.class)
@DisplayName("Property store")
class PropertyRepositoryTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17").withReuse(true);

  @Autowired private TestEntityManager em;

  @Autowired private PropertyStore store;

  @Test
  @DisplayName(
      "The one where two properties from the same seller are both returned by findBySellerId")
  void findsBySellerIdReturnsBothProperties() {
    String sellerId = "seller-001";
    em.persist(entity(UUID.randomUUID(), sellerId));
    em.persist(entity(UUID.randomUUID(), sellerId));
    em.flush();

    List<Property> results = store.findBySellerId(sellerId);

    assertThat(results).hasSize(2);
    assertThat(results).allSatisfy(p -> assertThat(p.sellerId()).isEqualTo(sellerId));
  }

  private PropertyEntity entity(UUID id, String sellerId) {
    return new PropertyEntity(
        id,
        sellerId,
        "123 Maple Street",
        "Springfield",
        "IL",
        "62701",
        "US",
        PropertyType.SINGLE_FAMILY,
        PropertyUsage.PRIMARY_RESIDENCE,
        1998,
        new BigDecimal("450000.00"),
        OwnershipStatus.FREE_AND_CLEAR,
        3,
        2,
        new BigDecimal("1850.00"),
        "Well-maintained ranch on a quiet street.",
        Instant.now());
  }
}
