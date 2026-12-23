package com.manasvi.project_management_backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:project_management_test;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=none",
		"app.jwt.secret=test-signing-secret-with-at-least-32-bytes",
		"app.jwt.expiration-ms=86400000"
})
class ProjectManagementBackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
