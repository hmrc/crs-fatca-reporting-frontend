/*
 * Copyright 2026 HM Revenue & Customs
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

package services

import connectors.FinancialInstitutionsConnector
import models.fileDetails.FiId
import models.financialInstitutions.FIDetail
import models.subscription.SubscriptionId
import models.{NoResultFound, UnExpectedResponse, UnexpectedJsResult}
import play.api.libs.json.Json
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.http.HttpErrorFunctions.is2xx

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class FiService @Inject() (connector: FinancialInstitutionsConnector)(implicit ec: ExecutionContext) {

  def getFi(id: SubscriptionId, fiId: FiId)(using HeaderCarrier): Future[FIDetail] =
    connector
      .getFi(id, fiId)
      .flatMap {
        case res if is2xx(res.status) =>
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
