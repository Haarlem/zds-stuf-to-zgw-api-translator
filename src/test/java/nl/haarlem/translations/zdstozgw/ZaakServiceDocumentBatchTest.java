package nl.haarlem.translations.zdstozgw;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import nl.haarlem.translations.zdstozgw.config.SpringContext;
import nl.haarlem.translations.zdstozgw.translation.zds.services.ZaakService;
import nl.haarlem.translations.zdstozgw.translation.zgw.client.ZGWClient;
import nl.haarlem.translations.zdstozgw.translation.zgw.model.ZgwEnkelvoudigInformatieObject;
import nl.haarlem.translations.zdstozgw.translation.zgw.model.ZgwEnkelvoudigInformatieObjectZoek;
import nl.haarlem.translations.zdstozgw.translation.zgw.model.ZgwZaakInformatieObject;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

/* Junie | 2026-12-18 | Verify case-document UUID lookups are batched in groups of at most 100. */
class ZaakServiceDocumentBatchTest {
    private static final int BATCH_SIZE = 100;
    private static ApplicationContext previousContext;

    @BeforeAll
    static void setUpContext() {
        previousContext = (ApplicationContext) ReflectionTestUtils.getField(SpringContext.class, "context");
        new SpringContext().setApplicationContext(mock(ApplicationContext.class));
    }

    @AfterAll
    static void restoreContext() {
        new SpringContext().setApplicationContext(previousContext);
    }

    @Test
    void batchesUuidLookupsAndAggregatesDocuments() {
        for (int inputSize : new int[] {0, 1, 100, 101, 200, 201}) {
            ZGWClient client = mock(ZGWClient.class);
            ZaakService service = new ZaakService(client, null, null);
            List<String> uuids = IntStream.range(0, inputSize)
                    .mapToObj(index -> "uuid-" + index)
                    .toList();
            List<ZgwZaakInformatieObject> zaakInformatieObjecten = uuids.stream()
                    .map(this::zaakDocument)
                    .toList();

            when(client.getZgwEnkelvoudigInformatieObjectenByUuids(any()))
                    .thenAnswer(invocation -> {
                        ZgwEnkelvoudigInformatieObjectZoek zoek = invocation.getArgument(0);
                        return zoek.uuidIn.stream().map(this::document).toList();
                    });

            List<ZgwEnkelvoudigInformatieObject> documenten = getDocumenten(
                    service, zaakInformatieObjecten);

            List<List<String>> expectedBatches = expectedBatches(uuids);
            ArgumentCaptor<ZgwEnkelvoudigInformatieObjectZoek> requestCaptor =
                    ArgumentCaptor.forClass(ZgwEnkelvoudigInformatieObjectZoek.class);
            verify(client, times(Math.max(1, expectedBatches.size())))
                    .getZgwEnkelvoudigInformatieObjectenByUuids(requestCaptor.capture());
            List<List<String>> actualBatches = requestCaptor.getAllValues().stream()
                    .map(zoek -> zoek.uuidIn)
                    .toList();

            assertEquals(expectedBatches, actualBatches);
            assertEquals(uuids, documenten.stream().map(document -> document.uid).toList());
        }
    }

    @Test
    void propagatesClientFailures() {
        ZGWClient client = mock(ZGWClient.class);
        ZaakService service = new ZaakService(client, null, null);
        RuntimeException failure = new RuntimeException("ZGW lookup failed");
        when(client.getZgwEnkelvoudigInformatieObjectenByUuids(any())).thenThrow(failure);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> getDocumenten(service, List.of(zaakDocument("uuid-0"))));

        assertSame(failure, thrown);
    }

    private List<List<String>> expectedBatches(List<String> uuids) {
        List<List<String>> batches = new ArrayList<>();
        for (int start = 0; start < uuids.size(); start += BATCH_SIZE) {
            int end = Math.min(start + BATCH_SIZE, uuids.size());
            batches.add(uuids.subList(start, end));
        }
        if (batches.isEmpty()) {
            batches.add(List.of());
        }
        return batches;
    }

    private List<ZgwEnkelvoudigInformatieObject> getDocumenten(
            ZaakService service, List<ZgwZaakInformatieObject> zaakInformatieObjecten) {
        return ReflectionTestUtils.invokeMethod(service, "getDocumenten", zaakInformatieObjecten);
    }

    private ZgwZaakInformatieObject zaakDocument(String uuid) {
        ZgwZaakInformatieObject zaakInformatieObject = new ZgwZaakInformatieObject();
        zaakInformatieObject.informatieobject = "https://example.test/documenten/" + uuid;
        return zaakInformatieObject;
    }

    private ZgwEnkelvoudigInformatieObject document(String uuid) {
        ZgwEnkelvoudigInformatieObject document = new ZgwEnkelvoudigInformatieObject();
        document.url = "https://example.test/documenten/" + uuid;
        return document;
    }
}
