package com.example.petcare.net;

/**
 * JSON of GET /api/rest_v1/page/summary/{title}. Only the fields the app
 * displays are mapped; Gson ignores the rest.
 */
public class WikiSummary {

    public String type;
    public String title;
    public String displaytitle;
    public String description;
    public String extract;
    public WikiImage thumbnail;
}
