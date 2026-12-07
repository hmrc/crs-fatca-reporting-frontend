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

import models.fileDetails.FiId
import models.financialInstitutions.*
import models.subscription.SubscriptionId
import models.{NoResultFound, UnExpectedResponse, UnexpectedJsResult}
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers.*
import play.api.http.Status.{INTERNAL_SERVER_ERROR, OK, UNPROCESSABLE_ENTITY}
import utils.ISpecBase

import scala.concurrent.Await
import scala.concurrent.duration.DurationInt


class FinancialInstitutionsConnectorSpec extends AnyFreeSpec with ISpecBase  {


  lazy val connector: FinancialInstitutionsConnector =
    app.injector.instanceOf[FinancialInstitutionsConnector]

  "FinancialInstitutionsConnector" - {
    "must return status as OK for viewFIs" in {
      val subscriptionId = "XE2ATCA0009234567"
      stubGetResponse(
        s"/crs-fatca-fi-management/financial-institutions/$subscriptionId",
        OK,
        body = testViewFIDetailsBody
      )
      val result = Await.result(connector.getAllFi(SubscriptionId(subscriptionId)), 2.seconds)
      result mustBe testFiDetails
    }

    "viewFi" - {
      "must return FIDetail when status is OK and JSON is valid" in {
        val subscriptionId = "XE2ATCA0009234567"
        val expectedFi     = testFiDetails.head
        val fiid           = expectedFi.FIID

        stubGetResponse(
          s"/crs-fatca-fi-management/financial-institutions/$subscriptionId/$fiid",
          OK,
          body = testSingleFIDetailBody
        )

        val result = connector.getFi(SubscriptionId(subscriptionId), FiId(fiid))
        result.futureValue mustBe Some(expectedFi)
      }

      "must fail with UnexpectedJsResult when status is OK but JSON is invalid" in {
        val subscriptionId = "XE2ATCA0009234567"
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

      "must fail with NoResultFound when status is 422 with errorCode 001" in {
        val subscriptionId = "XE2ATCA0009234567"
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

      "must fail with UnExpectedResponse when an unhandled status or errorCode is returned" in {
        val subscriptionId = "XE2ATCA0009234567"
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
  
}
