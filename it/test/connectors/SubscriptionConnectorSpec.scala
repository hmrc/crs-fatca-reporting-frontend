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

import models.subscription.*
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers.*
import play.api.Application
import play.api.http.Status.{INTERNAL_SERVER_ERROR, OK}
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.libs.json.Json
import uk.gov.hmrc.http.UpstreamErrorResponse
import utils.ISpecBase

import scala.concurrent.Await
import scala.concurrent.duration.DurationInt

class SubscriptionConnectorSpec extends AnyFreeSpec with ISpecBase  {

  lazy val connector: SubscriptionConnector =
    app.injector.instanceOf[SubscriptionConnector]

  "SubscriptionConnector" - {
    "must return Future success with response" in {
      val subscriptionID = SubscriptionId("testSubscriptionID")
      val readSubscriptionRequest = ReadSubscriptionRequest(subscriptionID.value)
      val response = DisplaySubscriptionResponse(
        DisplayResponseDetail(
          CrfaSubscriptionDetails(
            subscriptionID.value,
            Some("testBusinessNames"),
            true,
            ContactInformation(OrganisationDetails("testUser"), "testemail@test.com", None, None),
            None
          )
        )
      )
      stubPostResponse("/crs-fatca-registration/subscription/read-subscription", OK,
        Json.toJson(response).toString
      )

      whenReady(connector.readSubscription(readSubscriptionRequest)){
        result => assert(result.equals(response))
      }
    }
    "must return Exception" in {
      val subscriptionID = SubscriptionId("testSubscriptionID")
      val readSubscriptionRequest = ReadSubscriptionRequest(subscriptionID.value)
      stubPostResponse("/crs-fatca-registration/subscription/read-subscription",
        INTERNAL_SERVER_ERROR
      )

      val exception = intercept[UpstreamErrorResponse](Await.result(connector.readSubscription(readSubscriptionRequest), 1.seconds))
      exception.isInstanceOf[UpstreamErrorResponse] mustBe true
    }

  }
}
