package com.facturacion.backend.adaptadores.in.web;

import java.io.IOException;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/** Sirve la aplicación Angular compilada, que se incluye al empaquetar con el perfil «instalable». */
@Configuration
class ConfiguracionWeb implements WebMvcConfigurer {

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registro) {
		// Sin caché, para que después de actualizar no quede abierta la versión anterior.
		registro.addResourceHandler("/**").addResourceLocations("classpath:/static/")
				.setCacheControl(CacheControl.noCache()).resourceChain(true).addResolver(new PathResourceResolver() {

					/** Las pantallas, como /empresas, no son archivos: las resuelve Angular desde su página principal. */
					@Override
					protected Resource getResource(String ruta, Resource carpeta) throws IOException {
						Resource archivo = super.getResource(ruta, carpeta);
						boolean esPantalla = !ruta.startsWith("api/") && !ruta.contains(".");
						return archivo == null && esPantalla ? super.getResource("index.html", carpeta) : archivo;
					}
				});
	}

	@Override
	public void addViewControllers(ViewControllerRegistry registro) {
		registro.addViewController("/").setViewName("forward:/index.html");
	}
}
