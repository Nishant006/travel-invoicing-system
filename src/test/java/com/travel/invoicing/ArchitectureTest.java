package com.travel.invoicing;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

@AnalyzeClasses(packages = "com.travel.invoicing", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule CONTROLLER_SERVICE_REPOSITORY_LAYERS = layeredArchitecture()
            .consideringAllDependencies()
            .layer("Controller")
            .definedBy("..controller..")
            .layer("Service")
            .definedBy("..service..")
            .layer("Repository")
            .definedBy("..repository..")
            .whereLayer("Controller")
            .mayNotBeAccessedByAnyLayer()
            .whereLayer("Service")
            .mayOnlyBeAccessedByLayers("Controller")
            .whereLayer("Repository")
            .mayOnlyBeAccessedByLayers("Service");

    @ArchTest
    static final ArchRule CONTROLLERS_DO_NOT_TOUCH_ENTITIES = noClasses()
            .that()
            .resideInAPackage("..controller..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("..entity..");

    @ArchTest
    static final ArchRule PERSISTENCE_AND_MODEL_DO_NOT_DEPEND_ON_DTOS = noClasses()
            .that()
            .resideInAnyPackage("..entity..", "..repository..", "..model..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("..dto..");
}
