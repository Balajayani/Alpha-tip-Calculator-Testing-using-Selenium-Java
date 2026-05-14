@external
Feature: External Integrations - FinanceBuzz link behavior
  Validation of external FinanceBuzz link from Alpha Tip Calculator

  @TC047 @link @newtab @smoke
  Scenario: Verify "Click Here" opens FinanceBuzz article in new tab
    Given I open the ALPHA Tip Calculator page
    When I click the FinanceBuzz "Click Here" link
    Then the FinanceBuzz article should open successfully

  @TC048 @accessibility
  Scenario: Verify FinanceBuzz page loads successfully via keyboard
    Given I open the ALPHA Tip Calculator page
    When I activate the FinanceBuzz link using keyboard
    Then the FinanceBuzz page should load successfully