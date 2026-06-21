package com.hld.typeahead;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SearchTypeaheadApplication {

    public static void main(String[] args) {
        SpringApplication.run(SearchTypeaheadApplication.class, args);
    }
}
