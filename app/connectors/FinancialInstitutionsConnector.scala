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

import config.FrontendAppConfig
import models.{NoResultFound, UnExpectedResponse, UnexpectedJsResult}
import models.fileDetails.FiId
import models.financialInstitutions.FIDetail
import models.subscription.SubscriptionId
import play.api.libs.json.Json
import uk.gov.hmrc.http.HttpReads.Implicits.*
import uk.gov.hmrc.http.client.HttpClientV2
import uk.gov.hmrc.http.{HeaderCarrier, HttpReads, HttpResponse, StringContextOps}

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class FinancialInstitutionsConnector @Inject() (val config: FrontendAppConfig, val httpClient: HttpClientV2)(using ExecutionContext) {

  def getAllFi(subscriptionId: SubscriptionId)(using HeaderCarrier): Future[Seq[FIDetail]] =
    httpClient
      .get(url"${config.fIManagementUrl}/crs-fatca-fi-management/financial-institutions/${subscriptionId.value}")
      .execute[HttpResponse]
      .flatMap {
        case res if res.status == 200 =>
          (Json.parse(res.body) \ "ViewFIDetails" \ "ResponseDetails" \ "FIDetails")
            .validate[Seq[FIDetail]]
            .fold(
              errors => Future.failed(UnexpectedJsResult),
              value => Future.successful(value)
            )
        case res if res.status == 422 && (Json.parse(res.body) \ "errorDetail" \ "errorCode").as[String] == "001" => Future.failed(NoResultFound)
        case res =>
          Future.failed(UnExpectedResponse)
      }

  def getFi(subscriptionId: SubscriptionId, fiId: FiId)(using HeaderCarrier): Future[FIDetail] =
    httpClient
      .get(url"${config.fIManagementUrl}/crs-fatca-fi-management/financial-institutions/${subscriptionId.value}/${fiId.value}")
      .execute[HttpResponse]
      .flatMap {
        case res if res.status == 200 =>
          (Json.parse(res.body) \ "ViewFIDetails" \ "ResponseDetails" \ "FIDetails")
            .validate[FIDetail]
            .fold(
              errors => Future.failed(UnexpectedJsResult),
              value => Future.successful(value)
            )
        case res if res.status == 422 && (Json.parse(res.body) \ "errorDetail" \ "errorCode").as[String] == "001" => Future.failed(NoResultFound)
        case res =>
          Future.failed(UnExpectedResponse)
      }

}
