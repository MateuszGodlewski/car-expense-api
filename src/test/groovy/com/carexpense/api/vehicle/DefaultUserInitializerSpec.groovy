package com.carexpense.api.vehicle

import com.carexpense.api.AbstractIntegrationSpec
import com.carexpense.api.common.CurrentUserProvider
import com.carexpense.api.common.DefaultUserInitializer
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles

@ActiveProfiles('dev')
class DefaultUserInitializerSpec extends AbstractIntegrationSpec {

    @Autowired
    JdbcTemplate jdbc

    @Autowired
    DefaultUserInitializer initializer

    def 'dev profile creates the default user and initialization is idempotent'() {
        given:
        assert jdbc.queryForObject('SELECT count(*) FROM users WHERE id = ?', Long,
                CurrentUserProvider.DEFAULT_USER_ID) == 1

        when:
        initializer.run(null)

        then:
        jdbc.queryForObject('SELECT count(*) FROM users WHERE id = ?', Long,
                CurrentUserProvider.DEFAULT_USER_ID) == 1
    }
}