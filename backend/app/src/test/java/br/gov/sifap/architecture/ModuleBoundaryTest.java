package br.gov.sifap.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * T-005 — ModuleBoundaryTest
 *
 * Enforça Constitution §II (Modular Monolith First) e bounded-contexts.md §6:
 *
 *   1. Nenhum módulo pode importar de outro módulo (exceto shared-kernel).
 *   2. Apenas `shared-kernel` é dependência cross-módulo legítima.
 *   3. Não existem ciclos entre módulos.
 *
 * Convenção de pacotes:
 *   br.gov.sifap.beneficiarios.*
 *   br.gov.sifap.programas.*
 *   br.gov.sifap.calculo.*
 *   br.gov.sifap.pagamentos.*
 *   br.gov.sifap.auditoria.*
 *   br.gov.sifap.shared.*           (shared-kernel, importável por todos)
 */
@AnalyzeClasses(
        packages = "br.gov.sifap",
        importOptions = ImportOption.DoNotIncludeTests.class)
public class ModuleBoundaryTest {

    @ArchTest
    static final ArchRule modulos_nao_se_importam_entre_si =
            noClasses()
                    .that().resideInAPackage("br.gov.sifap.beneficiarios..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage(
                            "br.gov.sifap.programas..",
                            "br.gov.sifap.calculo..",
                            "br.gov.sifap.pagamentos..",
                            "br.gov.sifap.auditoria..")
                    .because("Beneficiarios não pode depender de outro modulo-* (apenas shared-kernel)");

    @ArchTest
    static final ArchRule programas_isolado =
            noClasses()
                    .that().resideInAPackage("br.gov.sifap.programas..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage(
                            "br.gov.sifap.beneficiarios..",
                            "br.gov.sifap.calculo..",
                            "br.gov.sifap.pagamentos..",
                            "br.gov.sifap.auditoria..")
                    .because("Programas não pode depender de outro modulo-*");

    @ArchTest
    static final ArchRule calculo_isolado =
            noClasses()
                    .that().resideInAPackage("br.gov.sifap.calculo..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage(
                            "br.gov.sifap.beneficiarios..",
                            "br.gov.sifap.programas..",
                            "br.gov.sifap.pagamentos..",
                            "br.gov.sifap.auditoria..")
                    .because("Calculo não pode depender de outro modulo-*");

    @ArchTest
    static final ArchRule pagamentos_isolado =
            noClasses()
                    .that().resideInAPackage("br.gov.sifap.pagamentos..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage(
                            "br.gov.sifap.beneficiarios..",
                            "br.gov.sifap.programas..",
                            "br.gov.sifap.calculo..",
                            "br.gov.sifap.auditoria..")
                    .because("Pagamentos não pode depender de outro modulo-*");

    @ArchTest
    static final ArchRule auditoria_isolada =
            noClasses()
                    .that().resideInAPackage("br.gov.sifap.auditoria..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage(
                            "br.gov.sifap.beneficiarios..",
                            "br.gov.sifap.programas..",
                            "br.gov.sifap.calculo..",
                            "br.gov.sifap.pagamentos..")
                    .because("Auditoria (Shared Kernel) não pode acoplar a modulo-* específico");

    @ArchTest
    static final ArchRule shared_kernel_nao_depende_de_modulos =
            noClasses()
                    .that().resideInAPackage("br.gov.sifap.shared..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage(
                            "br.gov.sifap.beneficiarios..",
                            "br.gov.sifap.programas..",
                            "br.gov.sifap.calculo..",
                            "br.gov.sifap.pagamentos..",
                            "br.gov.sifap.auditoria..")
                    .because("shared-kernel é folha — não conhece módulos de aplicação");

    @ArchTest
    static final ArchRule sem_ciclos_entre_modulos =
            slices()
                    .matching("br.gov.sifap.(*)..")
                    .should().beFreeOfCycles();
}
