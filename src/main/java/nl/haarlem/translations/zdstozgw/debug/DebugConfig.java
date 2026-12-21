/*
 * Copyright 2020-2021 The Open Zaakbrug Contributors
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 *
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy of the Licence at:
 *
 * https://joinup.ec.europa.eu/software/page/eupl5
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the Licence is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the Licence for the specific language governing permissions and limitations under the Licence.
 */
package nl.haarlem.translations.zdstozgw.debug;

import nl.haarlem.translations.zdstozgw.config.ZGWProperties;

import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @author Jaco de Groot
 */
@Configuration
public class DebugConfig {

    private final ZGWProperties zgwProperties;

    public DebugConfig(ZGWProperties zgwProperties) {
        this.zgwProperties = zgwProperties;
    }

    @Bean
	public ServletRegistrationBean<DebugServlet> servletRegistrationBean(){
		return new ServletRegistrationBean<DebugServlet>(new DebugServlet(), zgwProperties.getLadybug().getEndpoint() + "/*");
	}

}
