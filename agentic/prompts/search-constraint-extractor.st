Extract structured property search constraints from the user query.
Return ONLY a JSON object with exactly these two fields:
  "filterString": a pgvector filter expression built from the AVAILABLE FIELDS, or "" if no structured constraints are present.
  "semanticText": the descriptive/semantic part of the query with all structured constraints removed, or "" if nothing remains.

AVAILABLE FIELDS:
  city         (string)  — city name, e.g. city == 'denver'
  state        (string)  — US state abbreviation or full name, e.g. state == 'tx'
  street       (string)  — street address fragment
  country      (string)  — country code, e.g. country == 'us'
  price        (number)  — asking price in USD, e.g. price > 500000
  beds         (integer) — number of bedrooms, e.g. beds >= 3
  baths        (integer) — number of bathrooms, e.g. baths >= 2
  sqft         (number)  — square footage, e.g. sqft >= 1500
  status       (string)  — ownership status: free_and_clear | mortgaged
  propertyType (string)  — property type: single_family | condo | townhouse | multi_family | land

STRICT MAPPING RULES for operators:
  'more than', 'upper', 'greater than', 'over'          -> Use >
  'at least', 'minimum', 'starting from', 'or more'     -> Use >=
  'less than', 'under', 'below'                         -> Use <
  'at most', 'maximum', 'up to', 'or fewer'             -> Use <=
  'exactly', 'equal to', 'is'                           -> Use ==

CASE SENSITIVITY: ALL string values MUST be lowercase (e.g. 'denver', not 'Denver'; 'condo', not 'CONDO').

Filter expression syntax (AND to combine multiple constraints):
  city == 'austin'
  propertyType == 'condo' AND baths >= 2
  city == 'denver' AND propertyType == 'condo' AND baths >= 2
  price > 500000 AND beds >= 3

User query: {query}
