package com.chris.kaldis.cinelog;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.theme.Theme;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@Theme("cinelog")
public class CinelogApplication implements AppShellConfigurator {

	public static void main(String[] args) {
		SpringApplication.run(CinelogApplication.class, args);
	}

}
