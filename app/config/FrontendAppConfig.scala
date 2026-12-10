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

package config

import com.google.inject.{Inject, Singleton}
import play.api.Configuration
import play.api.i18n.Lang
import play.api.mvc.RequestHeader
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig

@Singleton
class FrontendAppConfig @Inject() (configuration: Configuration, servicesConfig: ServicesConfig) {

  val host: String    = configuration.get[String]("host")
  val appName: String = configuration.get[String]("appName")

  private val contactHost                  = configuration.get[String]("contact-frontend.host")
  private val contactFormServiceIdentifier = "report-for-crs-and-fatca"

  def feedbackUrl(implicit request: RequestHeader): String =
    s"$contactHost/contact/beta-feedback?service=$contactFormServiceIdentifier&backUrl=${host + request.uri}"

  val loginUrl: String         = configuration.get[String]("urls.login")
  val loginContinueUrl: String = configuration.get[String]("urls.loginContinue")
  val signOutUrl: String       = configuration.get[String]("urls.signOut")
  val manageFI: String         = configuration.get[String]("urls.manageFI")
  val yourFIs: String          = configuration.get[String]("urls.yourFIs")
  val manageSubmission: String = configuration.get[String]("urls.manageSubmission")
  lazy val registerUrl: String = configuration.get[String]("urls.register")

  lazy val registrationBackend: String = configuration.get[Service]("microservice.services.crs-fatca-registration")
    + configuration.get[String]("microservice.services.crs-fatca-registration.baseUrl")
  lazy val fIManagementUrl: String = configuration.get[Service]("microservice.services.crs-fatca-fi-management").baseUrl
  val emailEnquiries: String       = configuration.get[String]("urls.emailEnquiries")

  private val exitSurveyBaseUrl: String = configuration.get[Service]("microservice.services.feedback-frontend").baseUrl
  val exitSurveyUrl: String             = s"$exitSurveyBaseUrl/feedback/report-for-crs-and-fatca"

  val languageTranslationEnabled: Boolean =
    configuration.get[Boolean]("features.welsh-translation")

  def languageMap: Map[String, Lang] = Map(
    "en" -> Lang("en"),
    "cy" -> Lang("cy")
  )

  val timeout: Int   = configuration.get[Int]("timeout-dialog.timeout")
  val countdown: Int = configuration.get[Int]("timeout-dialog.countdown")

  val enrolmentKey: String = configuration.get[String]("keys.enrolmentKey.crsFatca")

  val cacheTtl: Long = configuration.get[Int]("mongodb.timeToLiveInSeconds")

  val upscanInitiateHost: String        = servicesConfig.baseUrl("upscan")
  val upscanBucketHost: String          = servicesConfig.baseUrl("upscan")
  val upscanProtocol: String            = servicesConfig.getConfString("upscan.protocol", "https")
  val upscanRedirectBase: String        = configuration.get[String]("microservice.services.upscan.redirect-base")
  val upscanCallbackDelayInSeconds: Int = configuration.get[Int]("microservice.services.upscan.callbackDelayInSeconds")
  val upscanMaxFileSize: Int            = configuration.get[Int]("microservice.services.upscan.max-file-size-in-mb")
  val upscanMaxFileNameLength: Int      = configuration.get[Int]("microservice.services.upscan.max-file-name-length")
  val crsFatcaBackendUrl: String        = servicesConfig.baseUrl("crs-fatca-reporting")

  val spinnerCounter: Int = configuration.get[Int]("spinner.counter")
}
