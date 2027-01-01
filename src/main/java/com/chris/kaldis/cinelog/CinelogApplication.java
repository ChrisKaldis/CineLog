package com.chris.kaldis.cinelog;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Inline;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.theme.Theme;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@Push
@Theme("cinelog")
@Inline(value = "theme-init.js", wrapping = Inline.Wrapping.JAVASCRIPT)
public class CinelogApplication implements AppShellConfigurator {

	public static void main(String[] args) {
		SpringApplication.run(CinelogApplication.class, args);
	}

}
