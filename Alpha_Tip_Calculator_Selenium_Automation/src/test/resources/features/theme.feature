@ui @theme
Feature: UI/UX & Theme – Validate theme via body class only

  @TC044 @theme-switch
  Scenario: Verify theme switch updates body.class
    Given I open the ALPHA Tip Calculator page
    And the body class should be empty (light mode)
    When I toggle the theme
    Then the body class should be "dark"
    When I toggle the theme
    Then the body class should be empty (light mode)

  @TC045 @theme-persist
  Scenario: Verify dark mode persists across reloads via body.class
    Given I open the ALPHA Tip Calculator page
    And the body class should be empty (light mode)
    When I toggle the theme
    Then the body class should be "dark"
    When I reload the page
    Then the body class should be "dark"