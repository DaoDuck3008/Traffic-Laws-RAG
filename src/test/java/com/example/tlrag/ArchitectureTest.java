package com.example.tlrag;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.example.tlrag", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domain_is_plain_java = classes()
            .that().resideInAPackage("com.example.tlrag.domain..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "com.example.tlrag.domain..");

    @ArchTest
    static final ArchRule application_does_not_know_infrastructure = noClasses()
            .that().resideInAPackage("com.example.tlrag.application..")
            .should().dependOnClassesThat().resideInAPackage("com.example.tlrag.infrastructure..");

    /** application chỉ được dùng Spring cho stereotype và transaction. */
    @ArchTest
    static final ArchRule application_stays_framework_light = noClasses()
            .that().resideInAPackage("com.example.tlrag.application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework.web..", "org.springframework.data..", "org.springframework.http..",
                    "org.springframework.security..", "jakarta..");

    @ArchTest
    static final ArchRule inbound_adapters_do_not_use_outbound_adapters = noClasses()
            .that().resideInAPackage("com.example.tlrag.infrastructure.adapter.inbound..")
            .should().dependOnClassesThat().resideInAPackage("com.example.tlrag.infrastructure.adapter.outbound..");

    @ArchTest
    static final ArchRule controllers_use_input_ports_only = noClasses()
            .that().resideInAPackage("com.example.tlrag.infrastructure.adapter.inbound.web.controller..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.example.tlrag.application.service..", "com.example.tlrag.application.port.outbound..")
            // chưa có controller nào
            .allowEmptyShould(true);
}
