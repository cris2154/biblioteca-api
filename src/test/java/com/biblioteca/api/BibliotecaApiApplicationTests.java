package com.biblioteca.api;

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
import static org.hamcrest.Matchers.hasKey;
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

@SpringBootTest(properties = "app.cors.allowed-origins=http://localhost:4200, https://biblioteca-ui.up.railway.app/")
@AutoConfigureMockMvc
@Transactional
class BibliotecaApiApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void listaLibrosSembrados() throws Exception {
		mockMvc.perform(get("/api/libros"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()", greaterThan(0)))
				.andExpect(jsonPath("$[0].tienePortada").value(true));
	}

	@Test
	void filtraLibrosPorTextoGeneroYDisponibilidad() throws Exception {
		mockMvc.perform(get("/api/libros")
						.param("q", "clean")
						.param("genero", "TECNOLOGIA")
						.param("soloDisponibles", "true"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[*].genero", everyItem(is("TECNOLOGIA"))))
				.andExpect(jsonPath("$[*].disponible", everyItem(is(true))));
	}

	@Test
	void devuelve404SiLibroNoExiste() throws Exception {
		mockMvc.perform(get("/api/libros/99999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
	}

	@Test
	void validaCamposObligatoriosAlCrearLibro() throws Exception {
		mockMvc.perform(post("/api/libros")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"titulo\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors", hasKey("titulo")))
				.andExpect(jsonPath("$.fieldErrors", hasKey("isbn")));
	}

	@Test
	void creaAutorCorrectamente() throws Exception {
		mockMvc.perform(post("/api/autores")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nombre":"Mario Vargas Llosa","nacionalidad":"Peruana","anioNacimiento":1936}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.totalLibros").value(0));
	}

	@Test
	void prestaYDevuelveEjemplarConControlDeStock() throws Exception {
		mockMvc.perform(patch("/api/libros/7/prestar"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.stock").value(0))
				.andExpect(jsonPath("$.disponible").value(false));

		mockMvc.perform(patch("/api/libros/7/prestar"))
				.andExpect(status().isConflict());

		mockMvc.perform(patch("/api/libros/7/devolver"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.stock").value(1))
				.andExpect(jsonPath("$.disponible").value(true));
	}

	@Test
	void impideEliminarAutorConLibrosAsociados() throws Exception {
		mockMvc.perform(delete("/api/autores/1"))
				.andExpect(status().isConflict());
	}

	@Test
	void permiteCorsSinBarraFinal() throws Exception {
		mockMvc.perform(get("/api/libros/resumen")
						.header("Origin", "https://biblioteca-ui.up.railway.app"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "https://biblioteca-ui.up.railway.app"))
				.andExpect(jsonPath("$.totalLibros", greaterThan(0)))
				.andExpect(jsonPath("$.librosConLectura", greaterThan(0)));
	}

	@Test
	void subeLeeYDescargaPortadaWebpYArchivo() throws Exception {
		MockMultipartFile portada = new MockMultipartFile(
				"file",
				"portada.webp",
				"image/webp",
				new byte[]{0x52, 0x49, 0x46, 0x46, 0x01, 0x02, 0x03}
		);

		mockMvc.perform(multipart("/api/libros/2/portada").file(portada))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tienePortada").value(true));

		mockMvc.perform(get("/api/libros/2/portada"))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Content-Type-Options", "nosniff"))
				.andExpect(content().contentType("image/webp"));

		MockMultipartFile pdf = new MockMultipartFile(
				"file",
				"capitulo-1.pdf",
				"application/pdf",
				"%PDF-1.4\ncontenido".getBytes(StandardCharsets.UTF_8)
		);

		mockMvc.perform(multipart("/api/libros/2/archivo").file(pdf))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tieneArchivo").value(true))
				.andExpect(jsonPath("$.archivoNombre").value("capitulo-1.pdf"))
				.andExpect(jsonPath("$.archivoTipo").value("application/pdf"));

		mockMvc.perform(get("/api/libros/2/archivo").param("download", "true"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("attachment")))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("capitulo-1.pdf")));

		mockMvc.perform(delete("/api/libros/2"))
				.andExpect(status().isNoContent());
	}

	@Test
	void rechazaFormatoPeligrosoComoHtml() throws Exception {
		MockMultipartFile html = new MockMultipartFile(
				"file",
				"malicioso.html",
				"text/html",
				"<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8)
		);

		mockMvc.perform(multipart("/api/libros/1/archivo").file(html))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("Formato no admitido")));
	}

	@Test
	void devuelveActuatorHealth() throws Exception {
		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));
	}
}
