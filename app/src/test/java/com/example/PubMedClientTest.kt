package com.example

import com.example.data.remote.HttpClientFactory
import com.example.data.remote.PubMedClient
import com.example.domain.model.EvidenceLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PubMedClientTest {

    @Test
    fun parsePubMedXmlPreservesInlineTagsAndLabels() {
        val sampleXml = """
            <?xml version="1.0" encoding="UTF-8" ?>
            <PubmedArticleSet>
              <PubmedArticle>
                <MedlineCitation>
                  <PMID Version="1">38123456</PMID>
                  <Article>
                    <Journal>
                      <ISOAbbreviation>Br J Psychiatry</ISOAbbreviation>
                      <JournalIssue>
                        <PubDate><Year>2024</Year></PubDate>
                      </JournalIssue>
                    </Journal>
                    <ArticleTitle>Efficacy of <i>lithium</i> versus <i>valproate</i> in bipolar I disorder: a randomized controlled trial.</ArticleTitle>
                    <Abstract>
                      <AbstractText Label="BACKGROUND">Patients with <i>bipolar I</i> disorder have high relapse rates (p &lt; 0.05<sup>1</sup>).</AbstractText>
                      <AbstractText Label="RESULTS">Lithium reduced relapse by 35% (HR 0.65, 95% CI 0.50-0.84).</AbstractText>
                    </Abstract>
                    <AuthorList>
                      <Author><LastName>Sharma</LastName><Initials>P</Initials></Author>
                      <Author><LastName>Patel</LastName><Initials>R</Initials></Author>
                    </AuthorList>
                    <PublicationTypeList>
                      <PublicationType>Randomized Controlled Trial</PublicationType>
                    </PublicationTypeList>
                  </Article>
                </MedlineCitation>
                <PubmedData>
                  <ArticleIdList>
                    <ArticleId IdType="pubmed">38123456</ArticleId>
                    <ArticleId IdType="doi">10.1192/bjp.2024.10</ArticleId>
                  </ArticleIdList>
                </PubmedData>
              </PubmedArticle>
            </PubmedArticleSet>
        """.trimIndent()

        val client = PubMedClient(HttpClientFactory.sharedClient)
        val parsed = client.parsePubMedXml(sampleXml)

        assertEquals(1, parsed.size)
        val item = parsed.first()
        assertEquals("38123456", item.pmid)
        assertEquals("10.1192/bjp.2024.10", item.doi)
        assertEquals(2024, item.year)
        assertEquals("Br J Psychiatry", item.journal)
        assertEquals("Sharma P, Patel R", item.authors)
        assertEquals(EvidenceLevel.RCT, item.evidenceLevel)
        assertTrue(item.title.contains("lithium versus valproate in bipolar I disorder"))
        assertTrue(item.abstractText.contains("BACKGROUND: Patients with bipolar I disorder have high relapse rates"))
        assertTrue(item.abstractText.contains("RESULTS: Lithium reduced relapse by 35%"))
    }
}
