package nl.haarlem.translations.zdstozgw.config.model;

import lombok.Data;

@Data
public class LadybugUserConfiguration {
    private String endpoint = "/debug";
    private String username = "ladybug";
    private String password = "ladybug";
}
