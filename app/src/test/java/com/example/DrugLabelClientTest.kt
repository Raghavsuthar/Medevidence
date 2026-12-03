package com.example

import com.example.data.remote.DrugLabelClient
import com.example.data.remote.HttpClientFactory
import org.junit.Assert.assertTrue
import org.junit.Test

class DrugLabelClientTest {

    @Test
    fun normalizesIndianInnDrugNamesAndBuildsValidFdaUrl() {
        val client = DrugLabelClient(HttpClientFactory.sharedClient)
        val valproateAliases = client.normalizeForFda("valproate")
        assertTrue("valproic acid" in valproateAliases)
        assertTrue("divalproex sodium" in valproateAliases)

        val paracetamolAliases = client.normalizeForFda("paracetamol")
        assertTrue("acetaminophen" in paracetamolAliases)

        val url = client.buildOpenFdaSearchUrl("valproic acid", 2)
        val urlStr = url.toString()
        assertTrue(urlStr.startsWith("https://api.fda.gov/drug/label.json"))
        assertTrue(urlStr.contains("valproic"))
    }
}
