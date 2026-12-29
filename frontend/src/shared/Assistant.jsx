import React, { useRef, useState } from 'react'
import { ArrowUpRight, BookOpen, CalendarDays, ClipboardCheck, DoorOpen, GraduationCap,
  KeyRound, Mail, Megaphone, MessageCircleMore, RotateCcw, Send, Users, X, Boxes } from 'lucide-react'
import { matchQuestion, questions } from './faq'
import './assistant.css'

const icons = {
  rooms: DoorOpen, review: DoorOpen, login: KeyRound, password: KeyRound, week: CalendarDays,
  meetings: CalendarDays, mine: CalendarDays, absence: ClipboardCheck, proofs: ClipboardCheck,
  call: ClipboardCheck, news: Megaphone, notices: Megaphone, contact: Mail, staff: Users,
  accounts: Users, clubs: Users, gear: Boxes, exams: GraduationCap, grades: GraduationCap,
  grading: GraduationCap, programs: GraduationCap,
}

export default function Assistant({ role }) {
  const panel = useRef(null)
  const input = useRef(null)
  const log = useRef(null)
  const [text, setText] = useState('')
  const [thread, setThread] = useState([])
  const menu = questions(role)
  function ask(question, topic) {
    if (!question) return
    setThread(previous => [...previous.slice(-19), {question, topic}])
    setText('')
    requestAnimationFrame(() => {
      log.current?.lastElementChild?.scrollIntoView({ block: 'start' })
    })
  }
  function reset() {
    setThread([])
    setText('')
    input.current.focus()
  }
  return <>
    <button className="help-launch" aria-label="Ouvrir l’assistant SmartCampus" aria-haspopup="dialog"
      onClick={() => panel.current.showModal()}><MessageCircleMore /></button>
    <dialog className="help-panel" data-guest={!role && !thread.length} ref={panel} aria-labelledby="help-title"
      onClick={e => { if (e.target === panel.current) panel.current.close() }}>
      <div className="help-shell">
        <div className="help-top">
          <MessageCircleMore />
          <div><h2 id="help-title">Assistant SmartCampus</h2><span>Questions fréquentes · ENSA Khouribga</span></div>
          {!!thread.length && <button onClick={reset} aria-label="Effacer la conversation"><RotateCcw /></button>}
          <button aria-label="Fermer l’assistant" onClick={() => panel.current.close()}><X /></button>
        </div>
        <div className="help-scroll" ref={log} role="log" aria-label="Conversation">
          <p className="help-answer">Bonjour ! Je vous aide à trouver votre chemin dans SmartCampus. Choisissez un sujet ou posez votre question.</p>
          {!thread.length && <div className="help-topics">
            {menu.map(topic => {
              const Icon = icons[topic.key] || BookOpen
              return <button key={topic.key} onClick={() => ask(topic.question, topic)}>
                <Icon /> {topic.label}
              </button>
            })}
          </div>}
          {thread.map(({question,topic}, index) => <div className="help-turn" key={index}>
            <p className="help-question">{question}</p>
            <div className="help-answer">
              {topic ? topic.answer : 'Je n’ai pas trouvé de réponse dans la FAQ. Essayez un mot-clé ou choisissez une autre question.'}
              <a href={topic?.href || '/#contact'} onClick={() => panel.current.close()}>
                {topic ? topic.label : 'Contacter l’école'} <ArrowUpRight />
              </a>
            </div>
            {index === thread.length - 1 && <button className="help-more" onClick={reset}>Toutes les questions</button>}
          </div>)}
        </div>
        <form className="help-form" onSubmit={event => {
          event.preventDefault()
          ask(text.trim(), matchQuestion(menu, text))
        }}>
          <input ref={input} aria-label="Votre question" placeholder="Posez une question…" maxLength={300}
            autoComplete="off" value={text} onChange={e => setText(e.target.value)} />
          <button disabled={!text.trim()} aria-label="Envoyer la question"><Send /></button>
        </form>
      </div>
    </dialog>
  </>
}
