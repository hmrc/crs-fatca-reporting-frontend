/*
 * Copyright 2025 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package connectors

import models.{NoResultFound, UnExpectedResponse, UnexpectedJsResult}
import models.fileDetails.FiId
import models.financialInstitutions.*
import models.subscription.SubscriptionId
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers.*
import play.api.http.Status.{INTERNAL_SERVER_ERROR, OK, UNPROCESSABLE_ENTITY}
import utils.ISpecBase

import scala.concurrent.Await
import scala.concurrent.duration.DurationInt

class FinancialInstitutionsConnectorSpec extends AnyFreeSpec with ISpecBase with ScalaFutures {

  lazy val connector: FinancialInstitutionsConnector =
    app.injector.instanceOf[FinancialInstitutionsConnector]

  "FinancialInstitutionsConnector" - {
    "must return status as OK for viewFIs" in new TestContext {
      val subscriptionId = "XE512345678"
      stubGetResponse(
        s"/crs-fatca-fi-management/financial-institutions/$subscriptionId",
        OK,
        body = testViewFIDetailsBody
      )
      val result = Await.result(connector.getAllFi(SubscriptionId(subscriptionId)), 2.seconds)
      result mustBe testFiDetails
    }

    "viewFi" - {
      "must return FIDetail when status is OK and JSON is valid" in new TestContext {
        val subscriptionId = "XE512345678"
        val expectedFi     = testFiDetails.head
        val fiid           = expectedFi.FIID

        stubGetResponse(
          s"/crs-fatca-fi-management/financial-institutions/$subscriptionId/$fiid",
          OK,
          body = testSingleFIDetailBody
        )

        val result = connector.getFi(SubscriptionId(subscriptionId), FiId(fiid))
        result.futureValue mustEqual expectedFi
      }

      "must fail with UnexpectedJsResult when status is OK but JSON is invalid" in new TestContext {
        val subscriptionId = "XE512345678"
        val fiid           = testFiDetails.head.FIID
        val invalidJson    = """{"ViewFIDetails": {"ResponseDetails": {"FIDetails": {"invalid": "field"}}}}"""

        stubGetResponse(
          s"/crs-fatca-fi-management/financial-institutions/$subscriptionId/$fiid",
          OK,
          body = invalidJson
        )

        val result = connector.getFi(SubscriptionId(subscriptionId), FiId(fiid))
        result.failed.futureValue mustEqual UnexpectedJsResult
      }

      "must fail with NoResultFound when status is 422 with errorCode 001" in new TestContext {
        val subscriptionId = "XE512345678"
        val fiid           = testFiDetails.head.FIID
        val notFoundJson   = """{"errorDetail": {"errorCode": "001"}}"""

        stubGetResponse(
          s"/crs-fatca-fi-management/financial-institutions/$subscriptionId/$fiid",
          UNPROCESSABLE_ENTITY,
          body = notFoundJson
        )

        val result = connector.getFi(SubscriptionId(subscriptionId), FiId(fiid))
        result.failed.futureValue mustEqual NoResultFound
      }

      "must fail with UnExpectedResponse when an unhandled status or errorCode is returned" in new TestContext {
        val subscriptionId = "XE512345678"
        val fiid           = testFiDetails.head.FIID
        val errorBody      = "Error details"

        stubGetResponse(
          s"/crs-fatca-fi-management/financial-institutions/$subscriptionId/$fiid",
          INTERNAL_SERVER_ERROR,
          body = errorBody
        )

        val result = connector.getFi(SubscriptionId(subscriptionId), FiId(fiid))
        result.failed.futureValue mustEqual UnExpectedResponse
      }
    }
  }

  trait TestContext {

    val testFiDetails: Seq[FIDetail] =
      Seq(
        FIDetail(
          "683373339",
          "First FI",
          "XE512345678",
          Seq.empty,
          Some("689355555"),
          IsFIUser = true,
          AddressDetails = AddressDetails(
            AddressLine1 = "22",
            AddressLine2 = Some("Test Street"),
            AddressLine3 = Some("Test Town"),
            AddressLine4 = Some("Test Town"),
            CountryCode = Some("GB"),
            PostalCode = Some("Test 2RE")
          ),
          PrimaryContactDetails = Some(
            ContactDetails(
              ContactName = "User one",
              EmailAddress = "userone@example.com",
              PhoneNumber = Some("0444458888")
            )
          ),
          SecondaryContactDetails = Some(
            ContactDetails(
              ContactName = "User Two",
              EmailAddress = "usertwo@example.com",
              PhoneNumber = Some("0333458888")
            )
          )
        ),
        FIDetail(
          "683373300",
          "Second FI",
          "XE512345678",
          Seq.empty,
          Some("689344444"),
          IsFIUser = false,
          AddressDetails = AddressDetails(
            AddressLine1 = "22",
            AddressLine2 = Some("Test Street"),
            AddressLine3 = Some("Test Town"),
            AddressLine4 = Some("Test Town"),
            CountryCode = Some("GB"),
            PostalCode = Some("Test 2RE")
          ),
          PrimaryContactDetails = Some(
            ContactDetails(
              ContactName = "User two",
              EmailAddress = "usertwo@example.com",
              PhoneNumber = Some("0223458888")
            )
          ),
          SecondaryContactDetails = Some(
            ContactDetails(
              ContactName = "User Three",
              EmailAddress = "userthree@example.com",
              PhoneNumber = Some("0123456789")
            )
          )
        )
      )

    val testSingleFIDetailBody: String =
      """{
        |  "ViewFIDetails": {
        |    "ResponseDetails": {
        |      "FIDetails": {
        |        "FIID": "683373339",
        |        "FIName": "First FI",
        |        "SubscriptionID": "XE512345678",
        |        "TINDetails": [],
        |        "GIIN": "689355555",
        |        "IsFIUser": true,
        |        "AddressDetails": {
        |          "AddressLine1": "22",
        |          "AddressLine2": "Test Street",
        |          "AddressLine3": "Test Town",
        |          "AddressLine4": "Test Town",
        |          "CountryCode": "GB",
        |          "PostalCode": "Test 2RE"
        |        },
        |        "PrimaryContactDetails": {
        |          "ContactName": "User one",
        |          "EmailAddress": "userone@example.com",
        |          "PhoneNumber": "0444458888"
        |        },
        |        "SecondaryContactDetails": {
        |          "ContactName": "User Two",
        |          "EmailAddress": "usertwo@example.com",
        |          "PhoneNumber": "0333458888"
        |        }
        |      }
        |    }
        |  }
        |}""".stripMargin

    val testViewFIDetailsBody: String =
      """{
        |  "ViewFIDetails": {
        |    "ResponseDetails": {
        |      "FIDetails": [
        |        {
        |          "FIID": "683373339",
        |          "FIName": "First FI",
        |          "SubscriptionID": "XE512345678",
        |          "TINDetails": [],
        |          "GIIN": "689355555",
        |          "IsFIUser": true,
        |          "AddressDetails": {
        |            "AddressLine1": "22",
        |            "AddressLine2": "Test Street",
        |            "AddressLine3": "Test Town",
        |            "AddressLine4": "Test Town",
        |            "CountryCode": "GB",
        |            "PostalCode": "Test 2RE"
        |          },
        |          "PrimaryContactDetails": {
        |            "ContactName": "User one",
        |            "EmailAddress": "userone@example.com",
        |            "PhoneNumber": "0444458888"
        |          },
        |          "SecondaryContactDetails": {
        |            "ContactName": "User Two",
        |            "EmailAddress": "usertwo@example.com",
        |            "PhoneNumber": "0333458888"
        |          }
        |        },
        |        {
        |          "FIID": "683373300",
        |          "FIName": "Second FI",
        |          "SubscriptionID": "XE512345678",
        |          "TINDetails": [],
        |          "GIIN": "689344444",
        |          "IsFIUser": false,
        |          "AddressDetails": {
        |            "AddressLine1": "22",
        |            "AddressLine2": "Test Street",
        |            "AddressLine3": "Test Town",
        |            "AddressLine4": "Test Town",
        |            "CountryCode": "GB",
        |            "PostalCode": "Test 2RE"
        |          },
        |          "PrimaryContactDetails": {
        |            "ContactName": "User two",
        |            "EmailAddress": "usertwo@example.com",
        |            "PhoneNumber": "0223458888"
        |          },
        |          "SecondaryContactDetails": {
        |            "ContactName": "User Three",
        |            "EmailAddress": "userthree@example.com",
        |            "PhoneNumber": "0123456789"
        |          }
        |        }
        |      ]
        |    }
        |  }
        |}""".stripMargin
  }
}
