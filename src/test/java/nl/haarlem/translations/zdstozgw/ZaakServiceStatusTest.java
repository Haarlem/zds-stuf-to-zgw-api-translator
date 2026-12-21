package nl.haarlem.translations.zdstozgw;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import nl.haarlem.translations.zdstozgw.config.ModelMapperConfig;
import nl.haarlem.translations.zdstozgw.config.SpringContext;
import nl.haarlem.translations.zdstozgw.translation.zds.model.ZdsGerelateerde;
import nl.haarlem.translations.zdstozgw.translation.zds.model.ZdsZaak;
import nl.haarlem.translations.zdstozgw.translation.zds.services.ZaakService;
import nl.haarlem.translations.zdstozgw.translation.zgw.client.ZGWClient;
import nl.haarlem.translations.zdstozgw.translation.zgw.model.ZgwStatus;
import nl.haarlem.translations.zdstozgw.translation.zgw.model.ZgwStatusType;
import nl.haarlem.translations.zdstozgw.translation.zgw.model.ZgwZaak;
import nl.haarlem.translations.zdstozgw.translation.zgw.model.ZgwZaakType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.context.ApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

// Junie, 2026-11-26: Verify selection of the latest case status.
class ZaakServiceStatusTest {
    private static ApplicationContext previousContext;
    private final ZGWClient client = mock(ZGWClient.class);
    private final ModelMapper mapper = mock(ModelMapper.class);
    private final ZaakService service = new ZaakService(client, mapper, null);
    private ModelMapperConfig previousConfig;

    @BeforeAll
    static void setUpContext() {
        previousContext = (ApplicationContext) ReflectionTestUtils.getField(SpringContext.class, "context");
        new SpringContext().setApplicationContext(mock(ApplicationContext.class));
    }

    @AfterAll
    static void restoreContext() {
        new SpringContext().setApplicationContext(previousContext);
    }

    @BeforeEach
    void setUp() {
        previousConfig = ModelMapperConfig.singleton;
        ModelMapperConfig.singleton = new ModelMapperConfig(null);
        ModelMapperConfig.singleton.timeoffset = "0";
        ZgwZaak zaak = new ZgwZaak();
        zaak.url = "zaak-url";
        when(client.getZaakByIdentificatie("zaak-1")).thenReturn(zaak);
        when(client.getZaakTypeByZaak(zaak)).thenReturn(new ZgwZaakType());
        when(client.getStatusTypeByUrl(any())).thenReturn(new ZgwStatusType());
        when(mapper.map(any(ZgwZaak.class), org.mockito.ArgumentMatchers.eq(ZdsZaak.class)))
                .thenReturn(new ZdsZaak());
        when(mapper.map(any(ZgwStatus.class), org.mockito.ArgumentMatchers.eq(ZdsGerelateerde.class)))
                .thenAnswer(invocation -> new ZdsGerelateerde());
    }

    @AfterEach
    void tearDown() {
        ModelMapperConfig.singleton = previousConfig;
    }

    @Test
    void returnsOnlyStatusWithHighestDate() {
        when(client.getStatussenByZaakUrl("zaak-url")).thenReturn(List.of(
                status("2021-01-01T10:00:00.000000Z", "old"),
                status("2023-01-01T10:00:00.000000Z", "latest"),
                status("2022-01-01T10:00:00.000000Z", "middle")));

        ZdsZaak result = service.getZaakStatusByIdentificatie("zaak-1");

        assertEquals(1, result.heeft.size());
        assertEquals("latest", result.heeft.get(0).toelichting);
        assertEquals("20230101100000", result.heeft.get(0).datumStatusGezet);
    }

    @Test
    void returnsEmptyStatusesWhenNoneExist() {
        when(client.getStatussenByZaakUrl("zaak-url")).thenReturn(List.of());

        assertEquals(0, service.getZaakStatusByIdentificatie("zaak-1").heeft.size());
    }

    private ZgwStatus status(String date, String description) {
        ZgwStatus status = new ZgwStatus();
        status.statustype = "type-url";
        status.datumStatusGezet = date;
        status.statustoelichting = description;
        return status;
    }
}