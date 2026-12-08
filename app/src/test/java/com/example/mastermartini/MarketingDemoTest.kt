package com.example.mastermartini

import com.example.mastermartini.data.model.BusinessType
import com.example.mastermartini.data.repository.MarketingDemo
import org.junit.Assert.assertEquals
import org.junit.Test

class MarketingDemoTest {
    @Test
    fun leads_coverEveryBusinessType_sortedDescending() {
        val leads = MarketingDemo.leadsByRubro
        assertEquals(BusinessType.entries.toSet(), leads.map { it.first }.toSet())
        assertEquals(leads.map { it.second }.sortedDescending(), leads.map { it.second })
    }

    @Test
    fun totals_matchTheirParts() {
        assertEquals(MarketingDemo.leadsByRubro.sumOf { it.second }, MarketingDemo.totalLeads)
        assertEquals(MarketingDemo.samplesByStatus.sumOf { it.second }, MarketingDemo.totalSamples)
    }

    @Test
    fun topViewed_sortedDescending() {
        assertEquals(MarketingDemo.topViewed.map { it.second }.sortedDescending(), MarketingDemo.topViewed.map { it.second })
    }
}
