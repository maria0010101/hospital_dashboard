package com.example.hospital_dashboard.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.sql.DriverManager

/** 頂部 KPI：初診率(初診人次 ÷ 門診人次)與「排除疫苗施打人次」開關。 */
class KpiFirstVisitVaccineTest {

    @Test
    fun firstVisitRateIsFirstVisitsOverOpdVisits() = withRepo { repo ->
        val k = repo.kpiForMonth("115", "8")
        assertEquals(1900.0, k.opd, 0.001)
        assertEquals(300.0, k.er, 0.001)
        assertEquals(440.0, k.firstVisit, 0.001)
        assertEquals(440.0 / 1900.0 * 100, k.firstVisitRate!!, 0.0001)
        assertNull(KpiSet.EMPTY.firstVisitRate)
    }

    @Test
    fun excludeVaccineSubtractsVaccineVisitsFromOpdErAndFirstVisits() = withRepo { repo ->
        val k = repo.kpiForMonth("115", "8", excludeVaccine = true)
        // 門診扣 門診篩檢疫苗(50+10) + 流感疫苗(30+10)；急診扣 急診篩檢疫苗 20；初診扣 初診列 50+30
        assertEquals(1800.0, k.opd, 0.001)
        assertEquals(280.0, k.er, 0.001)
        assertEquals(360.0, k.firstVisit, 0.001)
        assertEquals(20.0, k.firstVisitRate!!, 0.0001)
        // 總診次不受開關影響
        assertEquals(repo.kpiForMonth("115", "8").sessions, k.sessions, 0.001)
    }

    @Test
    fun branchDetailsFollowVaccineSwitchAndSumBackToKpi() = withRepo { repo ->
        for (exclude in listOf(false, true)) {
            val k = repo.kpiForMonth("115", "8", exclude)
            assertEquals(k.opd, repo.branchKpiDetails("115", "8", "門診人次", exclude).sumOf { it.value }, 0.001)
            assertEquals(k.er, repo.branchKpiDetails("115", "8", "急診人次", exclude).sumOf { it.value }, 0.001)
        }
        val a = repo.branchKpiDetails("115", "8", DashboardRepo.FIRST_VISIT_RATE_METRIC, excludeVaccine = true)
            .single { it.branch == "甲院區" }
        assertEquals(320.0 / 1400.0 * 100, a.value, 0.0001)
        assertEquals(140.0 / 780.0 * 100, a.prior!!, 0.0001)
        // 年度累計：先加總 1–8 月初診與門診人次再相除
        assertEquals((270.0 + 320.0) / (900.0 + 1400.0) * 100, a.ytd!!, 0.0001)
        assertEquals(140.0 / 780.0 * 100, a.priorYtd!!, 0.0001)

        val raw = repo.branchKpiDetails("115", "8", DashboardRepo.FIRST_VISIT_RATE_METRIC)
            .single { it.branch == "甲院區" }
        assertEquals(400.0 / 1500.0 * 100, raw.value, 0.0001)
    }

    private fun withRepo(block: (DashboardRepo) -> Unit) {
        val file = File.createTempFile("hospital_kpi_first_visit", ".db")
        try {
            DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { conn ->
                conn.createStatement().use { s ->
                    s.execute(
                        "CREATE TABLE outpatient_service(year TEXT, month TEXT, ym TEXT, branch TEXT, branch_name TEXT, " +
                            "dept_div TEXT, dept TEXT, opd_visit_count TEXT, er_visit TEXT, first_visit_count TEXT, " +
                            "return_visit_count TEXT, lhy_first_visit TEXT, total_clinic_sessions TEXT)"
                    )
                    fun opd(y: String, m: String, b: String, dept: String, opd: Int, er: Int, first: Int) =
                        s.execute(
                            "INSERT INTO outpatient_service VALUES('$y','$m','$y${m.padStart(2, '0')}','B','$b'," +
                                "'內科部','$dept','$opd','$er','$first','0','0','10')"
                        )
                    opd("115", "8", "甲院區", "內科", 1000, 200, 300)
                    opd("115", "8", "甲院區", "外科", 500, 0, 100)
                    opd("115", "8", "乙院區", "內科", 400, 100, 40)
                    opd("115", "7", "甲院區", "內科", 900, 0, 270)
                    opd("114", "8", "甲院區", "內科", 800, 150, 160)
                    s.execute(
                        "CREATE TABLE vaccine_service(ym TEXT, branch TEXT, dept_name TEXT, visit_type TEXT, " +
                            "opd_vaccine_screen_count TEXT, er_vaccine_screen_count TEXT, flu_vaccine_count TEXT, " +
                            "year TEXT, month TEXT, branch_name TEXT)"
                    )
                    s.execute("INSERT INTO vaccine_service VALUES('11508','B','內科','初診','50','20','30','115','8','甲院區')")
                    s.execute("INSERT INTO vaccine_service VALUES('11508','B','內科','複診','10','0','10','115','8','甲院區')")
                    s.execute("INSERT INTO vaccine_service VALUES('11408','B','內科','初診','20','10','0','114','8','甲院區')")
                    s.execute("CREATE TABLE inpatient_service(year TEXT, month TEXT, branch_name TEXT, admission_count TEXT, admission_days TEXT)")
                    s.execute("CREATE TABLE bed_type_service(year TEXT, month TEXT, branch_name TEXT, major_category TEXT, admission_days TEXT, actual_bed_days TEXT)")
                    s.execute("CREATE TABLE offsite_clinic_service(year TEXT, month TEXT, branch_name TEXT, total TEXT)")
                    s.execute("CREATE TABLE accounting_report(year TEXT, month TEXT, branch_name TEXT, dialysis_count TEXT, opd_checkup_count TEXT, admission_checkup_count TEXT)")
                    s.execute("CREATE TABLE ops_management_indicators(year TEXT, month TEXT, branch_name TEXT, total_income_opd TEXT, total_income_admission TEXT, self_pay_income_opd TEXT, self_pay_income_admission TEXT)")
                }
            }
            JdbcHospitalDb(file).use { db -> block(DashboardRepo(db)) }
        } finally {
            file.delete()
        }
    }
}
