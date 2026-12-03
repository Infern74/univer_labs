package ru.unievents.arch;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@DisplayName("Архитектурные тесты ArchUnit (Clean Architecture)")
public class ArchitectureRulesTest {

    private static JavaClasses importedClasses;

    @BeforeAll
    static void setup() {
        importedClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("ru.unievents");
    }

    @Test
    @DisplayName("Правило 1: Доменный слой (domain) НЕ должен зависеть от слоя Web или Infrastructure")
    void domainShouldNotDependOnWebOrInfrastructure() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..domain..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("..web..", "..infrastructure..");

        rule.check(importedClasses);
    }

    @Test
    @DisplayName("Правило 2: Доменный слой (domain) НЕ должен зависеть от Spring Framework")
    void domainShouldNotDependOnSpringFramework() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..domain..")
                .should().dependOnClassesThat()
                .resideInAPackage("org.springframework..");

        rule.check(importedClasses);
    }

    @Test
    @DisplayName("Правило 3: Контроллеры (web) НЕ должны напрямую обращаться к репозиториям инфраструктуры")
    void webShouldNotAccessInfrastructureDirectly() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..web..")
                .should().dependOnClassesThat()
                .resideInAPackage("..infrastructure.persistence..");

        rule.check(importedClasses);
    }

    @Test
    @DisplayName("Правило 4: Отсутствие циклических зависимостей между модулями первого уровня")
    void noCyclicDependenciesBetweenTopLevelPackages() {
        ArchRule rule = slices()
                .matching("ru.unievents.(*)..")
                .should().beFreeOfCycles();

        rule.check(importedClasses);
    }
}
