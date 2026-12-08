package org.ikigaidigital.config.props;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.ZoneId;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.clock")
public class ClockProperties {

    private ZoneId zone = ZoneId.systemDefault();
}
