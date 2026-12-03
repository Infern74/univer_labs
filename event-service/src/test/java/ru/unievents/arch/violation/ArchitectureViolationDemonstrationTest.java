package ru.unievents.arch.violation;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Демонстрация обнаружения нарушения архитектуры через ArchUnit")
public class ArchitectureViolationDemonstrationTest {

    static class FakeDomainServiceWithIllegalDependency {
        private ru.unievents.events.web.EventController illegalWebControllerDependency;
    }

    @Test
    @DisplayName("ArchUnit гарантированно ловит намеренное архитектурное нарушение и выбрасывает AssertionError")
    void testArchUnitCatchesIntentionalViolation() {
        JavaClasses violatingClasses = new ClassFileImporter().importClasses(FakeDomainServiceWithIllegalDependency.class);

        ArchRule strictRule = noClasses()
                .should().dependOnClassesThat()
                .resideInAPackage("..web..");

        AssertionError error = assertThrows(AssertionError.class, () -> strictRule.check(violatingClasses));

        assertTrue(error.getMessage().contains("was violated"), "ArchUnit должен явно сообщить о нарушении правила");
        assertTrue(error.getMessage().contains("EventController"), "Сообщение об ошибке должно содержать имя запрещенного класса");
    }
}
