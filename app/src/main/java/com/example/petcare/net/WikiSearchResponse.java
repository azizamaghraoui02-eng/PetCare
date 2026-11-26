package com.example.petcare.net;

import java.util.List;

/**
 * JSON of GET /w/rest.php/v1/search/title?q=...&limit=1:
 * { "pages": [ { "id": 123, "key": "Labrador_Retriever", "title": "Labrador Retriever" } ] }
 */
public class WikiSearchResponse {

    public List<WikiSearchPage> pages;
}
