package com.chris.kaldis.cinelog;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class CinelogApplicationTests extends PostgresIntegrationSupport {

	@Test
	void contextLoads() {
	}

}
