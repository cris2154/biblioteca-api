package com.edificios.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.cors.allowed-origins=http://localhost:4200, https://edificios-ui.up.railway.app/")
@AutoConfigureMockMvc
@Transactional
class EdificiosApiApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listaDepartamentosSembradosConFotos() throws Exception {
        mockMvc.perform(get("/api/departamentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThan(0)))
                .andExpect(jsonPath("$[0].tieneFoto").value(true));
    }

    @Test
    void filtraDepartamentosPorHabitacionesBanosYEstado() throws Exception {
        mockMvc.perform(get("/api/departamentos")
                        .param("estado", "DISPONIBLE")
                        .param("minHabitaciones", "3")
                        .param("minBanos", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThan(0)))
                .andExpect(jsonPath("$[*].estado", everyItem(is("DISPONIBLE"))));
    }

    @Test
    void devuelve404SiDepartamentoNoExiste() throws Exception {
        mockMvc.perform(get("/api/departamentos/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void validaCamposObligatoriosAlCrearDepartamento() throws Exception {
        mockMvc.perform(post("/api/departamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", hasKey("cantidadHabitaciones")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("cantidadBanos")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("precioAlquiler")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("estado")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("idEdificio")));
    }

    @Test
    void creaEdificioYControlaCupoDeDepartamentos() throws Exception {
        String creado = mockMvc.perform(post("/api/edificios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "direccion": "Av. Arequipa 1540, Lince",
                                  "telefono": "+51 999 111 222",
                                  "encargado": "Jorge Chávez",
                                  "cantidadDepartamentos": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idEdificio").isNumber())
                .andExpect(jsonPath("$.cantidadDepartamentos").value(1))
                .andReturn().getResponse().getContentAsString();

        String id = creado.replaceAll(".*\"idEdificio\":(\\d+).*", "$1");

        mockMvc.perform(post("/api/departamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cantidadHabitaciones":2,"cantidadBanos":1,"precioAlquiler":1700.00,"estado":"DISPONIBLE","idEdificio":%s}
                                """.formatted(id)))
                .andExpect(status().isCreated());

        // El segundo departamento supera cantidadDepartamentos=1 -> 409
        mockMvc.perform(post("/api/departamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cantidadHabitaciones":1,"cantidadBanos":1,"precioAlquiler":1200.00,"estado":"DISPONIBLE","idEdificio":%s}
                                """.formatted(id)))
                .andExpect(status().isConflict());
    }

    @Test
    void alquilaYLiberaDepartamento() throws Exception {
        // Departamento 1 inicia DISPONIBLE
        mockMvc.perform(patch("/api/departamentos/1/alquilar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ALQUILADO"));

        mockMvc.perform(patch("/api/departamentos/1/alquilar"))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/departamentos/1/liberar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DISPONIBLE"));
    }

    @Test
    void impideEliminarEdificioConDepartamentosAsociados() throws Exception {
        mockMvc.perform(delete("/api/edificios/1"))
                .andExpect(status().isConflict());
    }

    @Test
    void permiteCorsYResumen() throws Exception {
        mockMvc.perform(get("/api/departamentos/resumen")
                        .header("Origin", "https://edificios-ui.up.railway.app"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://edificios-ui.up.railway.app"))
                .andExpect(jsonPath("$.totalEdificios", greaterThan(0)))
                .andExpect(jsonPath("$.totalDepartamentos", greaterThan(0)))
                .andExpect(jsonPath("$.conDocumentoDigital", greaterThan(0)));
    }

    @Test
    void subeLeeYDescargaFotoWebpYDocumentoPdf() throws Exception {
        MockMultipartFile foto = new MockMultipartFile(
                "file",
                "sala.webp",
                "image/webp",
                new byte[]{0x52, 0x49, 0x46, 0x46, 0x01, 0x02, 0x03}
        );

        mockMvc.perform(multipart("/api/departamentos/2/foto").file(foto))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tieneFoto").value(true));

        mockMvc.perform(get("/api/departamentos/2/foto"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().contentType("image/webp"));

        MockMultipartFile pdf = new MockMultipartFile(
                "file",
                "contrato-depto-2.pdf",
                "application/pdf",
                "%PDF-1.4\ncontrato".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/departamentos/2/documento").file(pdf))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tieneDocumento").value(true))
                .andExpect(jsonPath("$.documentoNombre").value("contrato-depto-2.pdf"));

        mockMvc.perform(get("/api/departamentos/2/documento").param("download", "true"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("attachment")))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("contrato-depto-2.pdf")));

        mockMvc.perform(delete("/api/departamentos/2"))
                .andExpect(status().isNoContent());
    }

    @Test
    void rechazaFormatoPeligrosoComoHtml() throws Exception {
        MockMultipartFile html = new MockMultipartFile(
                "file",
                "script.html",
                "text/html",
                "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/departamentos/1/documento").file(html))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Formato no admitido")));
    }

    @Test
    void devuelveActuatorHealth() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void registraYExportaLogsDeActividad() throws Exception {
        mockMvc.perform(get("/api/logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        mockMvc.perform(get("/api/logs/exportar"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("bitacora-inmobiliaria.log")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().string(containsString("HUAMANI YATACO, CRISTHIAN FELIX")));
    }

    @Test
    void validaCamposAlCrearEdificioYGeneraSimulacion() throws Exception {
        mockMvc.perform(post("/api/edificios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"direccion":"ab","telefono":"abc","encargado":"x","cantidadDepartamentos":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", hasKey("direccion")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("telefono")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("encargado")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("cantidadDepartamentos")));

        mockMvc.perform(post("/api/simulacion/generar"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.edificiosCreados").value(1))
                .andExpect(jsonPath("$.departamentosCreados").value(2));
    }
}
