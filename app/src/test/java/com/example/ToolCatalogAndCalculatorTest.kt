package com.example

import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolExecutionKind
import com.example.data.model.ToolWorkspace
import com.example.data.registry.DevAndUtilityToolRegistry
import com.example.data.registry.PdfToolRegistry
import com.example.data.registry.ToolCatalog
import com.example.engine.CalculatorMath
import com.example.engine.DevDataNetworkEngine
import com.example.engine.DevWebSecurityEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolCatalogAndCalculatorTest {

    @Test
    fun toolCatalogHasDynamicExpandedUniqueToolsIncludingAllSuites() {
        val all = ToolCatalog.allTools
        assertTrue("Expected at least 480 unique tools, got ${all.size}", all.size >= 480)
        assertEquals(all.size, all.distinctBy { it.id }.size)
        assertEquals(42, DevAndUtilityToolRegistry.devWebTools.size)
        assertEquals(23, DevAndUtilityToolRegistry.avDailyTools.size)
        assertEquals(12, DevAndUtilityToolRegistry.viralStudioTools.size)
        assertNotNull(ToolCatalog.getById("json_formatter"))
        assertNotNull(ToolCatalog.getById("ipv4_subnet_calculator"))
        assertNotNull(ToolCatalog.getById("audio_trimmer"))
        assertNotNull(ToolCatalog.getById("zip_archive_tool"))
        assertNotNull(ToolCatalog.getById("viral_nocrop_blur_dp"))
        assertNotNull(ToolCatalog.getById("viral_upi_collect_poster"))
        assertEquals(ToolWorkspace.DEV_WEB, ToolCatalog.getById("jwt_decoder")?.workspace)
        assertEquals(ToolWorkspace.AV_UTILITY, ToolCatalog.getById("pomodoro_timer")?.workspace)
        assertEquals(ToolExecutionKind.VIRAL_STUDIO_TOOL, ToolCatalog.getById("viral_quote_card_maker")?.executionKind)
    }

    @Test
    fun aiPdfToolsUseFirebaseOnlineAiAndAiExecutionKind() {
        val aiTools = PdfToolRegistry.allPdfTools.filter {
            it.subGroup.equals("Firebase AI Studio", ignoreCase = true)
        }
        assertTrue("Expected at least 19 AI PDF tools", aiTools.size >= 19)
        aiTools.forEach { tool ->
            assertEquals("Expected ONLINE_AI privacy for ${tool.id}", ProcessingPrivacy.ONLINE_AI, tool.privacy)
            assertEquals("Expected AI_PDF_TOOL execution for ${tool.id}", ToolExecutionKind.AI_PDF_TOOL, tool.executionKind)
        }
    }

    @Test
    fun calculatorMathComputesGstEmiAndUnitConversionsAccurately() {
        val excl = CalculatorMath.calculateGst(amount = 1000.0, ratePercent = 18.0, inclusive = false)
        assertEquals(1000.0, excl.netAmount, 0.01)
        assertEquals(180.0, excl.gstAmount, 0.01)
        assertEquals(90.0, excl.cgstAmount, 0.01)
        assertEquals(90.0, excl.sgstAmount, 0.01)
        assertEquals(1180.0, excl.totalAmount, 0.01)

        val incl = CalculatorMath.calculateGst(amount = 1180.0, ratePercent = 18.0, inclusive = true)
        assertEquals(1000.0, incl.netAmount, 0.01)
        assertEquals(180.0, incl.gstAmount, 0.01)
        assertEquals(1180.0, incl.totalAmount, 0.01)

        val zeroRateEmi = CalculatorMath.calculateEmi(principal = 12000.0, annualRatePercent = 0.0, tenureMonths = 12)
        assertEquals(1000.0, zeroRateEmi.monthlyEmi, 0.01)
        assertEquals(0.0, zeroRateEmi.totalInterest, 0.01)

        val loanEmi = CalculatorMath.calculateEmi(principal = 100000.0, annualRatePercent = 12.0, tenureMonths = 12)
        assertEquals(8884.88, loanEmi.monthlyEmi, 0.05)
        assertTrue(loanEmi.totalPayable > 100000.0)

        assertEquals(100.0, CalculatorMath.convertLengthMeters(1.0, "m", "cm"), 0.001)
        assertEquals(1000.0, CalculatorMath.convertWeightGrams(1.0, "kg", "g"), 0.001)
        assertEquals(212.0, CalculatorMath.convertTemperature(100.0, "°C", "°F"), 0.01)
    }

    @Test
    fun devWebSecurityEngineFormatsValidatesHashesAndDecodesJwt() {
        val jsonOk = DevWebSecurityEngine.formatJson("""{"a":1,"b":[2,3]}""", 2, minify = false)
        assertTrue(jsonOk.isSuccess)
        assertTrue(jsonOk.output.contains("\n"))
        assertFalse(DevWebSecurityEngine.formatJson("{bad}").isSuccess)

        val minCss = DevWebSecurityEngine.formatCss("/* c */ .a { color : red ; }", minify = true)
        assertEquals(".a{color:red}", minCss.output)

        val decodedUrl = DevWebSecurityEngine.urlDecode(DevWebSecurityEngine.urlEncode("a & b=1"))
        assertEquals("a & b=1", decodedUrl.output)

        val hashes = DevWebSecurityEngine.computeHashes("abc")
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", hashes.sha256)

        val jwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMiLCJuYW1lIjoiRmFzeW5xIn0.sig"
        val jwtRes = DevWebSecurityEngine.decodeJwt(jwt)
        assertTrue(jwtRes.isValid)
        assertTrue(jwtRes.payloadJson.contains("Fasynq"))

        val weak = DevWebSecurityEngine.analyzePasswordStrength("abc")
        val strong = DevWebSecurityEngine.analyzePasswordStrength("Fasynq#92!SecureVault")
        assertTrue(strong.entropyBits > weak.entropyBits)
    }

    @Test
    fun devDataNetworkEngineConvertsCsvYamlXmlSqlRegexCronSubnetAndUtm() {
        val jsonFromCsv = DevDataNetworkEngine.csvToJson("id,name\n1,Aarav\n2,Priya")
        assertTrue(jsonFromCsv.isSuccess)
        val csvRoundTrip = DevDataNetworkEngine.jsonToCsv(jsonFromCsv.output)
        assertTrue(csvRoundTrip.output.contains("Aarav"))

        val yamlToJson = DevDataNetworkEngine.yamlToJson("app: Fasynq\ntools: 261")
        assertTrue(yamlToJson.isSuccess)
        assertTrue(yamlToJson.output.contains("Fasynq"))

        val sql = DevDataNetworkEngine.formatSql("select id, name from users where active = 1")
        assertTrue(sql.output.contains("SELECT"))
        assertTrue(sql.output.contains("\nFROM"))

        val (matches, err) = DevDataNetworkEngine.evaluateRegex("\\d+", "Order 12 and 34")
        assertEquals(null, err)
        assertEquals(2, matches.size)

        val subnet = DevDataNetworkEngine.calculateIpv4Subnet("192.168.1.42/24")
        assertTrue(subnet.isValid)
        assertEquals("192.168.1.0", subnet.networkAddress)
        assertEquals("192.168.1.255", subnet.broadcastAddress)
        assertEquals(254L, subnet.usableHosts)

        assertTrue(DevDataNetworkEngine.explainCron("*/5 * * * 1-5").contains("Monday through Friday"))
        val utm = DevDataNetworkEngine.buildUtmUrl("https://minesaf.in", "whatsapp", "social", "launch", "", "")
        assertTrue(utm.contains("utm_source=whatsapp") && utm.contains("utm_campaign=launch"))
    }
}
