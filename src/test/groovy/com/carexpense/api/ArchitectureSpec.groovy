package com.carexpense.api

import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition
import spock.lang.Shared
import spock.lang.Specification

class ArchitectureSpec extends Specification {

    @Shared
    JavaClasses importedClasses = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.carexpense.api")

    def "API layer (controllers and DTOs) should not access repositories directly"() {
        given:
        def rule = ArchRuleDefinition.noClasses()
                .that().resideInAPackage("com.carexpense.api.*.api..")
                .should().dependOnClassesThat().haveSimpleNameEndingWith("Repository")
                .allowEmptyShould(true)

        expect:
        rule.check(importedClasses)
    }

    def "domain layer should not depend on API layer (controllers/DTOs)"() {
        given:
        def rule = ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAPackage("com.carexpense.api.*.api..")
                .allowEmptyShould(true)

        expect:
        rule.check(importedClasses)
    }

    def "feature modules should be free of cyclic dependencies"() {
        given:
        def rule = SlicesRuleDefinition.slices()
                .matching("com.carexpense.api.(*)..")
                .should().beFreeOfCycles()
                .allowEmptyShould(true)

        expect:
        rule.check(importedClasses)
    }

    def "feature modules should not access internal domain packages of other modules"() {
        given:
        def rule = ArchRuleDefinition.noClasses()
                .that().resideInAPackage("com.carexpense.api.fuel..")
                .should().dependOnClassesThat().resideInAnyPackage(
                "com.carexpense.api.vehicle.domain..",
                "com.carexpense.api.expense.domain.."
        )
                .allowEmptyShould(true)

        expect:
        rule.check(importedClasses)
    }
}
