package com.superreader.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 站点表与城市目录的一致性检查。上游 tripreader-data 只给拼音城市名，
 * 而苏州/宿州、福州/抚州在交通联合目录里是两对同音城市，按名字回填就会串城。
 */
class TransitMapDataTest {

    private val dataDir = File("src/main/assets/data")

    private fun rows(name: String): List<List<String>> =
        File(dataDir, name).readLines().filter { it.isNotBlank() }
            .map { line -> line.split(',').map { it.trim() } }

    private fun catalog(name: String): Map<String, String> =
        rows(name).drop(1).associate { it[0] to it.last() }

    @Test
    fun everyStationRowCityMatchesTheCityCode() {
        val names = mapOf("TU" to catalog("cities_tu.csv"), "CU" to catalog("cities_cu.csv"))
        val mismatched = rows("transit_map.csv").drop(1).filter { it.size >= 3 }.filter { row ->
            val known = names[row[0]]
            known != null && known.containsKey(row[1]) && known.getValue(row[1]) != row[2]
        }
        assertEquals("站点表城市名与城市目录不一致：" + mismatched.take(5), emptyList<List<String>>(), mismatched)
    }

    @Test
    fun keepsHomophonicCitiesApart() {
        val stations = rows("transit_map.csv").drop(1).filter { it.size >= 7 }
        val fuzhou = stations.filter { it[0] == "TU" && it[1] == "3910" }
        val suzhou = stations.filter { it[0] == "TU" && it[1] == "3050" }
        assertTrue("缺少福州站点行", fuzhou.isNotEmpty())
        assertTrue("缺少苏州站点行", suzhou.isNotEmpty())
        assertTrue(
            "3910 是福建福州，不能写成江西抚州",
            fuzhou.all { it[2] == "福州" } && fuzhou.any { it.last() == "福州大学" }
        )
        assertTrue(
            "3050 是江苏苏州，不能写成安徽宿州",
            suzhou.all { it[2] == "苏州" } && suzhou.any { it.last() == "木渎" }
        )
    }

    @Test
    fun resolvesTheHomophonicCitiesThroughTheCatalog() {
        val cities = catalog("cities_tu.csv")
        assertEquals("福州", cities["3910"])
        assertEquals("抚州", cities["4370"])
        assertEquals("苏州", cities["3050"])
        assertEquals("宿州", cities["3740"])
    }

    @Test
    fun resolvesTianjinAliasAndCountyLevelIssuerPlaces() {
        val db = TransitDatabase.load { name -> File("src/main/assets/$name").inputStream() }
        assertEquals("天津", db.cityName("TU", "1121"))
        assertEquals("南京", db.cityName("TU", "3018"))
        assertEquals("长岭县", db.issuerPlace("3104894899999999999")?.name)
        assertEquals("吉林省", db.issuerPlace("3104894899999999999")?.province)
        assertEquals("天津", db.issuerPlace("3104910299999999999")?.name)
    }

    @Test
    fun importsMetroAndBusTablesWithRepresentativeRows() {
        val db = TransitDatabase.load { name -> File("src/main/assets/$name").inputStream() }
        val tableRows = rows("transit_map.csv").size - 1
        assertTrue("站点表行数异常：$tableRows", tableRows >= 26000)

        val beijingMetro = db.resolveStation("TU", "1000", listOf("010001"))
        assertEquals("1号线", beijingMetro?.line)
        assertEquals("高井", beijingMetro?.station)

        val shanghaiMetro = db.resolveStation("TU", "2900", listOf("00010023"))
        assertEquals("1号线", shanghaiMetro?.line)
        assertEquals("人民广场", shanghaiMetro?.station)

        val shanghaiBus = db.resolveStation("TU", "2900", listOf("1151"))
        assertEquals("国际旅游度假区1", shanghaiBus?.line)

        val dalianBus = db.resolveStation("TU", "2220", listOf("29010000"))
        assertEquals("公交", dalianBus?.type)
        assertEquals("开发区公交", dalianBus?.station)
    }
}
