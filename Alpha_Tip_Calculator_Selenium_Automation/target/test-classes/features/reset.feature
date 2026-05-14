@ui @theme @reset
 Feature: Reset behavior – Inputs, Outputs, and Enablement
   As a user, I want Reset to clear inputs/outputs and only enable when there are changes

   # NOTE: Known bug — slider doesn't reset to "1"
   @TC041 @inputs @bug @quarantine
   Scenario: Reset clears all input fields to defaults
     Given I open the ALPHA Tip Calculator page
     When I enter non-default values in the form
     And I click Reset
     Then all input fields should be at their defaults

   @TC042 @outputs
   Scenario: Reset hides the result panel and clears inline errors
     Given I open the ALPHA Tip Calculator page
     And I generate a valid output
     When I click Reset
     Then the result panel should be hidden
     And all inline errors should be cleared

   # NOTE: This is expected to FAIL today (Reset is always enabled).
   @TC043 @enablement @bug @quarantine
   Scenario: Reset button is enabled only when changes exist
     Given I open the ALPHA Tip Calculator page
     Then the Reset button should be disabled on initial load
     When I change any input
     Then the Reset button should be enabled
     When I click Reset
     Then the Reset button should be disabled on initial load